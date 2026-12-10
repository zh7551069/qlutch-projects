// Package identity implements the learner OTP, session, onboarding, and profile API.
// SMS is mocked. Accounts, onboarding answers, locale, region preference,
// has_first_pack, and session token hashes go through Store. OTP challenges,
// graphic-code challenges, rate limits, and idempotency records stay in process memory.
// A graphic-code failure on otp/send is not stored on the idempotency key.
// A staging reveal route may be mounted only when the process environment is
// staging and a reveal token is configured. It is not a learner route.
// Other environments do not retain or return the code, and no environment logs it.
// When the environment is staging, verify also accepts one agreed internal-test
// code after the existing expiry and attempt gates. The issued code still
// verifies. Other environments do not accept that code, and it is not returned
// or logged.
// The identity HTTP API does not write has_first_pack. The knowledge domain does,
// through CompleteFirstPack. See docs/contracts/identity-a2.md and docs/contracts/identity-a3.md.
package identity
