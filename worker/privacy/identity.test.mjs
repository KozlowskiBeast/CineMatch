import test from 'node:test'
import assert from 'node:assert/strict'
import {identity} from './store.mjs'

for (const action of ['lookup','delete']) {
  test(action+' distinguishes authentication errors from service failures', async t => {
    const env = {FIREBASE_WEB_KEY:'fake'}
    const mock = t.mock.method(globalThis,'fetch',async () => new Response(null,{status:503}))
    for (const [status,message,expected] of [
      [503,'UNAVAILABLE',503],[429,'RATE_LIMIT',503],[400,'API_KEY_INVALID',503],
      [400,'TOKEN_EXPIRED',401],[400,'INVALID_ID_TOKEN',401],
      [400,'CREDENTIAL_TOO_OLD_LOGIN_AGAIN',401],[400,'UNKNOWN',503]
    ]) {
      mock.mock.mockImplementation(async () => Response.json({error:{message}},{status}))
      await assert.rejects(identity(env,'fake',action),{status:expected})
    }
    mock.mock.mockImplementation(async () => new Response('bad gateway',{status:401}))
    await assert.rejects(identity(env,'fake',action),{status:503})
  })
}

test('anonymous token cannot bypass recent login for a linked account',async t=>{
  const project='cinematch-985c3'
  const account={localId:'TestUser123456'}
  const claims={sub:account.localId,aud:project,iss:'https://securetoken.google.com/'+project,
    exp:Date.now()/1000+3600,auth_time:1,firebase:{sign_in_provider:'anonymous',identities:{}}}
  const token='fake.'+Buffer.from(JSON.stringify(claims)).toString('base64url')+'.fake'
  t.mock.method(globalThis,'fetch',async()=>Response.json({users:[account]}))
  const guest=await identity({},token)
  assert.equal(guest.anonymous,true)
  assert.equal(guest.recent,false)
  account.providerUserInfo=[{providerId:'google.com'}]
  assert.equal((await identity({},token)).anonymous,false)
})
