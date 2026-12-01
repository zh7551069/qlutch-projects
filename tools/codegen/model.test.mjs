import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import test from 'node:test'
import { parse } from 'yaml'
import { buildModel } from './model.mjs'

const spec = {
  openapi: '3.0.3',
  paths: {
    '/healthz': {
      get: {
        operationId: 'getHealth',
        responses: {
          200: {
            content: {
              'application/json': { schema: { $ref: '#/components/schemas/HealthStatus' } },
            },
          },
        },
      },
    },
  },
  components: {
    schemas: {
      HealthStatus: {
        type: 'object',
        required: ['status'],
        properties: { status: { type: 'string' } },
      },
    },
  },
}

test('builds a probe operation from component schemas', () => {
  const model = buildModel(spec)
  assert.equal(model.operations[0].goName, 'GetHealth')
  assert.equal(model.operations[0].path, '/healthz')
  assert.equal(model.schemas[0].fields[0].goName, 'Status')
  assert.equal(model.schemas[0].fields[0].required, true)
})

test('keeps a component request body and required header', () => {
  const withBody = structuredClone(spec)
  withBody.components.schemas.Echo = {
    type: 'object',
    required: ['status'],
    properties: { status: { type: 'string' } },
  }
  withBody.paths['/healthz'].post = {
    operationId: 'postHealth',
    parameters: [{ name: 'Idempotency-Key', in: 'header', required: true, schema: { type: 'string' } }],
    requestBody: {
      required: true,
      content: { 'application/json': { schema: { $ref: '#/components/schemas/Echo' } } },
    },
    responses: {
      200: {
        content: { 'application/json': { schema: { $ref: '#/components/schemas/HealthStatus' } } },
      },
    },
  }
  const model = buildModel(withBody)
  const post = model.operations.find((operation) => operation.operationId === 'postHealth')
  assert.equal(post.bodyName, 'Echo')
  assert.equal(post.bodyRequired, true)
  assert.equal(post.headers[0].name, 'Idempotency-Key')
  assert.equal(post.headers[0].required, true)
})

test('builds the merged identity contract without dropping operations', () => {
  const file = new URL('../../packages/contracts/openapi.yaml', import.meta.url)
  const model = buildModel(parse(readFileSync(file, 'utf8')))
  const ids = new Set(model.operations.map((operation) => operation.operationId))
  for (const id of [
    'getHealth',
    'getReady',
    'sendIdentityOtp',
    'verifyIdentityOtp',
    'refreshIdentitySession',
    'revokeIdentitySession',
    'getIdentityOnboarding',
    'putIdentityOnboarding',
    'getIdentityProfile',
    'putIdentityProfile',
  ]) {
    assert.equal(ids.has(id), true, id)
  }
  const send = model.operations.find((operation) => operation.operationId === 'sendIdentityOtp')
  assert.equal(send.bodyName, 'OtpSendRequest')
  assert.equal(send.headers.some((item) => item.name === 'Idempotency-Key' && item.required), true)
  const revoke = model.operations.find((operation) => operation.operationId === 'revokeIdentitySession')
  assert.equal(revoke.responseName, null)
  assert.equal(revoke.auth, 'optional')
  for (const id of [
    'createKnowledgePack',
    'createKnowledgeMaterialUploadUrl',
    'createKnowledgeImport',
    'getKnowledgeJob',
    'skipKnowledgeFirstPack',
  ]) {
    assert.equal(ids.has(id), true, id)
  }
  const job = model.operations.find((operation) => operation.operationId === 'getKnowledgeJob')
  assert.equal(job.path, '/v1/knowledge/jobs/{id}')
  assert.deepEqual(job.pathParams, [{ name: 'id', required: true }])
  assert.equal(ids.has('getHome'), true)
  assert.equal(ids.has('listKnowledgePacks'), false, 'pack 5 list GET is outside this merge')
  const home = model.operations.find((operation) => operation.operationId === 'getHome')
  assert.equal(home.method, 'GET')
  assert.equal(home.path, '/v1/home')
  assert.equal(home.auth, 'required')
  assert.equal(home.responseName, 'HomeSnapshot')
  const crystal = model.schemas.find((schema) => schema.name === 'CrystalState')
  assert.deepEqual(crystal.enumValues, ['unlearned', 'dusty', 'half_cleared', 'mastered'])
  const next = model.schemas.find((schema) => schema.name === 'NextStep')
  assert.deepEqual(next.enumValues, ['NEED_ONBOARDING', 'NEED_FIRST_PACK', 'READY_HOME'])
  const steps = model.schemas.find((schema) => schema.name === 'StepId')
  assert.deepEqual(steps.enumValues, [
    'nickname',
    'avatar',
    'age',
    'study_or_work',
    'identity',
    'how_to_address',
    'exam_track',
    'daily_time',
  ])
  const avatars = model.schemas.find((schema) => schema.name === 'AvatarPresetId')
  assert.deepEqual(avatars.enumValues, [
    'lion',
    'tiger',
    'panda',
    'elephant',
    'giraffe',
    'zebra',
    'penguin',
    'monkey',
    'hippo',
    'flamingo',
  ])
  const account = model.schemas.find((schema) => schema.name === 'AccountSummary')
  assert.deepEqual(
    account.fields.map((field) => field.jsonName),
    ['user_id', 'is_new_user', 'onboarding_completed', 'has_first_pack'],
  )
})

test('keeps one declared string path parameter', () => {
  const withPath = structuredClone(spec)
  withPath.paths['/v1/knowledge/jobs/{id}'] = {
    get: {
      operationId: 'getKnowledgeJob',
      parameters: [
        { name: 'id', in: 'path', required: true, schema: { type: 'string' } },
      ],
      responses: {
        200: {
          content: { 'application/json': { schema: { $ref: '#/components/schemas/HealthStatus' } } },
        },
      },
    },
  }
  const model = buildModel(withPath)
  const job = model.operations.find((operation) => operation.operationId === 'getKnowledgeJob')
  assert.equal(job.pathParams[0].name, 'id')
  assert.equal(job.pathParams[0].required, true)
})

test('keeps optional string and integer query parameters', () => {
  const withQuery = structuredClone(spec)
  withQuery.paths['/v1/knowledge/packs/{pack_id}/materials'] = {
    get: {
      operationId: 'listKnowledgePackMaterials',
      parameters: [
        { name: 'pack_id', in: 'path', required: true, schema: { type: 'string' } },
        { name: 'limit', in: 'query', required: false, schema: { type: 'integer' } },
        { name: 'cursor', in: 'query', schema: { type: 'string', minLength: 1 } },
      ],
      responses: {
        200: {
          content: { 'application/json': { schema: { $ref: '#/components/schemas/HealthStatus' } } },
        },
      },
    },
  }
  const model = buildModel(withQuery)
  const listed = model.operations.find((operation) => operation.operationId === 'listKnowledgePackMaterials')
  assert.deepEqual(listed.queryParams, [
    { name: 'limit', required: false, type: 'integer' },
    { name: 'cursor', required: false, type: 'string' },
  ])
})

test('rejects a request body without a component schema', () => {
  const withBody = structuredClone(spec)
  withBody.paths['/healthz'].get.requestBody = { required: true, content: { 'application/json': {} } }
  assert.throws(() => buildModel(withBody), /request body/)
})
