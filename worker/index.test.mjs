import test from 'node:test'
import assert from 'node:assert/strict'
import worker from './index.mjs'

const secret = 'fixture-token-only'
const env = { TMDB_API_KEY: secret, LIMIT: { limit: async () => ({ success: true }) } }
const memory = new Map()
globalThis.caches = { default: {
  match: async req => memory.get(req.url)?.clone(),
  put: async (req, res) => memory.set(req.url, res)
} }
function run(path, settings = env, method = 'GET') {
  return worker.fetch(new Request('https://catalog.example' + path, { method }),
    settings, { waitUntil() {} })
}
test('rejects unknown routes, credentials, duplicate and invalid parameters', async () => {
  for (const path of ['/account', '/movie/1?api_key=no', '/tv/1?language=pl-PL&language=en',
    '/discover/movie?page=501', '/discover/tv?include_adult=true', '/search/movie', '/movie/1?constructor=a']) {
    assert.ok([400,404].includes((await run(path)).status))
  }
  assert.equal((await run('/movie/1', env, 'POST')).status, 405)
  assert.equal((await run('/movie/1', {})).status, 503)
  assert.equal((await run('/movie/1', { ...env, LIMIT: { limit: async () => ({success:false}) } })).status, 429)
})
test('only upstream gets the key, searches bypass cache and upstream errors stay private', async t => {
  const mock = t.mock.method(globalThis, 'fetch', async (url, opts) => {
    assert.equal(url.origin, 'https://api.themoviedb.org')
    assert.ok(url.pathname.startsWith('/3/'))
    assert.equal(url.searchParams.get('api_key'), secret)
    assert.equal(opts.redirect, 'manual')
    return Response.json({ id: 1 })
  })
  for (const path of ['/movie/1', '/tv/1/recommendations?page=2', '/movie/1/watch/providers',
    '/genre/tv/list', '/movie/now_playing?region=PL', '/watch/providers/movie?watch_region=PL',
    '/tv/on_the_air?timezone=Europe%2FWarsaw', '/discover/movie?primary_release_date.lte=2026-01-01&with_genres=12%2C18&vote_average.gte=7.0',
    '/discover/tv?with_watch_providers=8%7C9&sort_by=first_air_date.desc']) {
    assert.equal((await run(path)).status, 200)
  }
  await run('/movie/1')
  assert.equal(mock.mock.callCount(), 9)
  for (let i=0; i<2; i++) assert.equal((await run('/search/movie?query=Łódź')).status, 200)
  assert.equal(mock.mock.callCount(), 11)
  assert.ok([...memory.keys()].every(k => !k.includes(secret) && !k.includes('/search/')))
  mock.mock.mockImplementation(async () => new Response(secret, { status: 401 }))
  const response = await run('/tv/45')
  assert.equal(response.status, 502)
  assert.ok(!(await response.text()).includes(secret))
})
