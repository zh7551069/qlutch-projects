import assert from 'node:assert/strict'
import { readdirSync, readFileSync, statSync } from 'node:fs'
import { resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const root = resolve(fileURLToPath(new URL('.', import.meta.url)), '../..')
const phoneTabs = ['首页', 'Live', '知识包', '好友', '我的']
const harmonyTabs = ['首页', '做题', 'PK', '好友', '我的']

function text(rel) {
  return readFileSync(resolve(root, rel), 'utf8')
}

function same(left, right) {
  assert.equal(text(left), text(right), `${left} drifted from ${right}`)
}

function assertTabs(rel, marker, labels) {
  const source = text(rel)
  const count = source.split(marker).length - 1
  assert.equal(count, 5, `${rel} should reserve exactly five root tabs`)
  for (const label of labels) {
    assert.equal(source.includes(label), true, `${rel} missing ${label}`)
  }
  assert.equal(source.includes('知识地图'), false, `${rel} must not add a knowledge-map root tab`)
}

for (const rel of [
  'apps/ios/Qlutch/ContentView.swift',
  'apps/android/app/src/main/java/cn/com/qlutch/app/MainActivity.kt',
]) {
  assertTabs(rel, 'BridgeTab(', phoneTabs)
}
assertTabs('apps/harmony/entry/src/main/ets/pages/Index.ets', 'BridgeTab(', harmonyTabs)

for (const rel of [
  'packages/contracts/gen/go/client.go',
  'packages/contracts/gen/typescript/client.ts',
  'packages/contracts/gen/swift/QlutchClient.swift',
  'packages/contracts/gen/kotlin/dev/qlutch/contract/QlutchClient.kt',
  'packages/contracts/gen/arkts/QlutchClient.ets',
]) {
  const source = text(rel)
  assert.equal(source.includes('DO NOT EDIT'), true, `${rel} is not marked generated`)
  assert.equal(/getHealth|GetHealth/.test(source), true, `${rel} missing health operation`)
}

same(
  'packages/contracts/gen/swift/QlutchClient.swift',
  'apps/ios/Qlutch/Generated/QlutchClient.swift',
)
same(
  'packages/contracts/gen/kotlin/dev/qlutch/contract/QlutchClient.kt',
  'apps/android/app/src/main/java/dev/qlutch/contract/QlutchClient.kt',
)
same(
  'packages/contracts/gen/arkts/QlutchClient.ets',
  'apps/harmony/entry/src/main/ets/generated/QlutchClient.ets',
)

for (const rel of [
  'apps/harmony/build-profile.json5',
  'apps/harmony/oh-package.json5',
  'apps/harmony/entry/src/main/module.json5',
  'apps/harmony/AppScope/app.json5',
]) {
  JSON.parse(text(rel))
}

const ios = text('apps/ios/Qlutch.xcodeproj/project.pbxproj')
assert.equal(ios.includes('PBXFileSystemSynchronizedRootGroup'), true)
assert.equal(ios.includes('PRODUCT_BUNDLE_IDENTIFIER = cn.com.qlutch.app'), true)
assert.equal(ios.includes('QLUTCH_E1_API'), true)
assert.equal(ios.includes('INFOPLIST_FILE = Info-E1.plist'), true)
assert.equal(ios.includes('name = Staging'), true)
const gradle = text('apps/android/gradle/libs.versions.toml')
assert.equal(gradle.includes('agp = "9.5.1"'), true)

const e1Api = 'https://qlutch.strict-rabbit.com'
const testApi = 'https://qlutch-test.strict-rabbit.com'
const androidGradle = text('apps/android/app/build.gradle.kts')
assert.equal(androidGradle.includes('qlutch.e1.api'), true)
assert.equal(androidGradle.includes(e1Api), false)
assert.equal(androidGradle.includes('http://qlutch.strict-rabbit.com'), false)
assert.equal(androidGradle.includes('47.93.180.37'), false)
assert.equal(androidGradle.includes(`${e1Api}:`), false)
const androidNet = text('apps/android/app/src/main/res/xml/network_security_config.xml')
for (const host of ['10.0.2.2', '127.0.0.1', 'localhost']) {
  assert.equal(androidNet.includes(host), false, `android cleartext still has ${host}`)
}
assert.equal(androidNet.includes('47.93.180.37'), false)
assert.equal(androidNet.includes('qlutch.strict-rabbit.com'), false)
const androidDebugNet = text('apps/android/app/src/debug/res/xml/network_security_config.xml')
assert.equal(androidDebugNet.includes('47.93.180.37'), false)
assert.equal(androidDebugNet.includes(e1Api), false)
assert.equal(androidDebugNet.includes(testApi), false)
assert.equal(text('apps/android/app/src/main/java/cn/com/qlutch/app/ApiConfig.kt').includes('BuildConfig.API_BASE_URL'), false)

const iosConfig = text('apps/ios/Qlutch/ApiConfig.swift')
assert.equal(iosConfig.includes('http://127.0.0.1:4710'), false)
assert.equal(iosConfig.includes(e1Api), false)
assert.equal(iosConfig.includes('http://qlutch.strict-rabbit.com'), false)
assert.equal(iosConfig.includes('47.93.180.37'), false)
assert.equal(iosConfig.includes(':4710")!'), false)
const environmentsText = text('config/environments.json')
const environments = JSON.parse(environmentsText)
assert.equal(environments.defaultEnvironment, 'test')
assert.equal(environments.environments.test.label, '测试环境')
assert.equal(environments.environments.test.apiBaseUrl, testApi)
assert.equal(environments.environments.prod.label, '生产环境')
assert.equal(environments.environments.prod.apiBaseUrl, e1Api)
assert.equal(Array.isArray(environments.environments.prod.reserved), false)
assert.deepEqual(environments.environments.prod.reserved, {})
for (const host of ['47.93.180.37', '127.0.0.1', 'localhost', '10.0.2.2']) {
  assert.equal(environmentsText.includes(host), false, `environments.json contains ${host}`)
}
function assertNoEnvironmentsCopy(rel) {
  const found = []
  const visit = (current) => {
    for (const name of readdirSync(current)) {
      const full = resolve(current, name)
      if (statSync(full).isDirectory()) visit(full)
      else if (name === 'environments.json') found.push(full)
    }
  }
  visit(resolve(root, rel))
  assert.deepEqual(found, [], `${rel} must not commit environments.json`)
}
assertNoEnvironmentsCopy('apps/android/app/src')
assertNoEnvironmentsCopy('apps/ios/Qlutch')
for (const rel of [
  'apps/android/app/src/main/java/cn/com/qlutch/app/ApiConfig.kt',
  'apps/ios/Qlutch/ApiConfig.swift',
]) {
  assert.equal(text(rel).includes('environments.json'), true, `${rel} does not read environments.json`)
}
const iosLocal = text('apps/ios/Info.plist')
assert.equal(iosLocal.includes('NSAllowsLocalNetworking'), true)
assert.equal(iosLocal.includes('47.93.180.37'), false)
assert.equal(iosLocal.includes('qlutch.strict-rabbit.com'), false)
assert.equal(iosLocal.includes('NSAllowsArbitraryLoads'), false)
const iosE1 = text('apps/ios/Info-E1.plist')
assert.equal(iosE1.includes('NSAllowsLocalNetworking'), true)
assert.equal(iosE1.includes('47.93.180.37'), false)
assert.equal(iosE1.includes('NSExceptionAllowsInsecureHTTPLoads'), false)
assert.equal(iosE1.includes('NSAllowsArbitraryLoads'), false)
const iosScheme = text('apps/ios/Qlutch.xcodeproj/xcshareddata/xcschemes/Qlutch.xcscheme')
assert.equal(iosScheme.includes('buildConfiguration = "Debug"'), true)
assert.equal(iosScheme.includes('Staging'), false)
const e1Scheme = text('apps/ios/Qlutch.xcodeproj/xcshareddata/xcschemes/Qlutch-E1.xcscheme')
assert.equal(e1Scheme.includes('buildConfiguration = "Staging"'), true)
assert.equal(e1Scheme.includes('buildConfiguration = "Debug"'), false)

const harmony = text('apps/harmony/build-profile.json5')
const harmonyProfile = JSON.parse(harmony)
const products = harmonyProfile.app.products
assert.equal(products.find((item) => item.name === 'default').buildOption.arkOptions.buildProfileFields.API_BASE_URL, 'http://127.0.0.1:4710')
assert.equal(products.find((item) => item.name === 'e1').buildOption.arkOptions.buildProfileFields.API_BASE_URL, e1Api)
assert.equal(harmony.includes('http://qlutch.strict-rabbit.com'), false)
assert.equal(harmony.includes('47.93.180.37'), false)
assert.equal(harmony.includes(`${e1Api}:`), false)
assert.equal(text('apps/harmony/entry/src/main/ets/config/ApiConfig.ets').includes('BuildProfile.API_BASE_URL'), true)
const harmonyNet = JSON.parse(text('apps/harmony/entry/src/main/resources/base/profile/network_config.json'))
assert.equal(harmonyNet['network-security-config']['base-config'].cleartextTrafficPermitted, true)

const homeRules = [
  'apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeRules.kt',
  'apps/ios/Qlutch/Home/HomeRules.swift',
  'apps/harmony/entry/src/main/ets/home/HomeRules.ets',
]
const homeUi = [
  'apps/harmony/entry/src/main/ets/home/HomeScreen.ets',
]
const homeV1Ui = [
  'apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeV1Screen.kt',
  'apps/ios/Qlutch/Home/HomeV1Screen.swift',
]
const sharedCopy = [
  '还没有进行中的练习',
  '还没有好友，邀请后就可以一起 PK',
  '好友还没有最近练习',
  '还没有知识包，先导入一份教材',
  '还没有对话',
  '线上挑战',
  '向好友发起 PK',
  '不是账户结算',
  '占位',
]
for (const rel of homeRules) {
  const source = text(rel)
  for (const phrase of sharedCopy) {
    assert.equal(source.includes(phrase), true, `${rel} missing ${phrase}`)
  }
  assert.equal(source.includes('inviteWindow') || source.includes('INVITE_WINDOW_SECONDS') || source.includes('/ 10'), true, `${rel} missing the 10 second window`)
  assert.equal(source.includes('inviteVisible'), true, `${rel} missing inviteVisible`)
  assert.equal(source.includes('remainingSeconds <= 0'), true, `${rel} missing the zero-remaining hide`)
  assert.equal(source.includes('currentTimeMillis') || source.includes('Date()') || source.includes('time.Now'), false, `${rel} uses the device clock for invites`)
}
for (const rel of homeUi) {
  const source = text(rel)
  for (const phrase of ['我想学', '搜索知识包', '接着练', '我的知识包', '最近对话', '好友最近在练', '邀请好友', '接受邀约', '文件', '照片', '更多']) {
    assert.equal(source.includes(phrase), true, `${rel} missing ${phrase}`)
  }
}
// Android and iOS ship HomeV1 only. The old home page is gone, so these
// phrases are the copy that page still shows. Harmony stays on the list above.
const homeV1Copy = ['我想学', '接着学', '我的卡组', '最近聊天', '好友挑战', '学校排行榜', '邀请好友', '最近对话', '文件', '照片', '更多', '开始学习']
for (const rel of homeV1Ui) {
  const source = text(rel)
  for (const phrase of homeV1Copy) {
    assert.equal(source.includes(phrase), true, `${rel} missing ${phrase}`)
  }
  assert.equal(source.includes('看老首页'), false, `${rel} still has the old-home switch`)
  assert.equal(source.includes('对稿验收'), false, `${rel} still has the compare bar`)
}
assert.equal(text('apps/android/app/src/main/java/cn/com/qlutch/app/home/HomeScreen.kt').includes('fun HomeScreen('), false)
assert.equal(text('apps/ios/Qlutch/Home/HomeScreen.swift').includes('struct HomeScreen'), false)

for (const rel of [
  'apps/android/app/src/main/java/cn/com/qlutch/app/flow/IdentityApi.kt',
  'apps/ios/Qlutch/Flow/IdentityClient.swift',
  'apps/harmony/entry/src/main/ets/flow/IdentityApi.ets',
]) {
  const source = text(rel)
  assert.equal(source.includes('/internal/staging/otp/reveal'), false, `${rel} calls the staging reveal route`)
  const lines = source.split('\n')
  const onboarding = lines.filter((line) => line.includes('/v1/identity/onboarding'))
  const methods = onboarding
    .map((line) => line.match(/["'](GET|PUT|POST|PATCH|DELETE)["']/)?.[1])
    .filter(Boolean)
  assert.deepEqual(methods.slice().sort(), ['GET', 'PUT'], `${rel} onboarding verbs`)
  assert.equal(onboarding.some((line) => /\bpost\s*\(/i.test(line)), false, `${rel} posts onboarding`)
  const writeLine = lines.find((line, index) => {
    if (!line.includes('/v1/identity/onboarding')) return false
    return lines.slice(Math.max(0, index - 15), index).some((prev) => prev.includes('writeOnboarding'))
  })
  assert.equal(typeof writeLine, 'string', `${rel} writeOnboarding does not call /v1/identity/onboarding`)
  assert.match(writeLine, /["']PUT["']/, `${rel} writeOnboarding must PUT`)
  assert.doesNotMatch(writeLine, /["']POST["']|\bpost\s*\(/i, `${rel} writeOnboarding must not POST`)
}

function inviteFill(remainingSeconds) {
  const left = remainingSeconds < 0 ? 0 : remainingSeconds
  const ratio = 1 - left / 10
  if (ratio < 0) return 0
  if (ratio > 1) return 1
  return ratio
}

function inviteVisible(remainingSeconds, expiresAt, serverTime) {
  if (remainingSeconds <= 0) return false
  const expires = Date.parse(expiresAt)
  const server = Date.parse(serverTime)
  if (Number.isNaN(expires) || Number.isNaN(server)) return true
  return expires > server
}

assert.equal(inviteFill(5), 179 / 358)
assert.equal(inviteFill(0), 1)
assert.equal(inviteFill(10), 0)
assert.equal(inviteVisible(5, '2030-01-01T00:00:10Z', '2030-01-01T00:00:05Z'), true)
assert.equal(inviteVisible(5, '2020-01-01T00:00:10Z', '2020-01-01T00:00:05Z'), true)
assert.equal(inviteVisible(5, 'not-a-time', 'also-not'), true)
assert.equal(inviteVisible(0, '2030-01-01T00:00:10Z', '2030-01-01T00:00:05Z'), false)
assert.equal(inviteVisible(4, '2030-01-01T00:00:10Z', '2030-01-01T00:00:10Z'), false)
const shown = [
  { remaining_seconds: 0, expires_at: '2030-01-01T00:00:10Z' },
  { remaining_seconds: 6, expires_at: '2030-01-01T00:00:16Z' },
].filter((item) => inviteVisible(item.remaining_seconds, item.expires_at, '2030-01-01T00:00:10Z'))
assert.equal(shown.length, 1)
assert.equal(inviteFill(shown[0].remaining_seconds), 0.4)
const hidden = [{ remaining_seconds: 0, expires_at: '2030-01-01T00:00:10Z' }]
  .filter((item) => inviteVisible(item.remaining_seconds, item.expires_at, '2030-01-01T00:00:10Z'))
assert.equal(hidden.length, 0)

console.log('client shell checks passed')
