// Public, read-only catalogue. Never forward the client's headers, body or destination.
const language = { language: /^pl-PL$/ }
const paged = { ...language, page: /^(?:[1-9]\d?|[1-4]\d\d|500)$/ }
const rating = /^(?:[0-9](?:\.\d{1,8})?|10(?:\.0+)?)$/
const date = /^(?:19|20)\d{2}-(?:0[1-9]|1[0-2])-(?:0[1-9]|[12]\d|3[01])$/
const discover = {
  ...paged,
  watch_region: /^PL$/,
  include_adult: /^false$/,
  with_watch_monetization_types: /^flatrate\|free\|ads\|rent\|buy$/,
  with_watch_providers: /^[1-9]\d{0,6}(?:\|[1-9]\d{0,6}){0,199}$/,
  with_genres: /^[1-9]\d{0,6}(?:[|,][1-9]\d{0,6}){0,59}$/,
  'vote_count.gte': /^(50|200)$/,
  'vote_average.gte': rating,
  'vote_average.lte': rating
}
const routes = [
  [/^\/(movie|tv)\/[1-9]\d{0,9}$/, language],
  [/^\/(movie|tv)\/[1-9]\d{0,9}\/recommendations$/, paged],
  [/^\/(movie|tv)\/[1-9]\d{0,9}\/watch\/providers$/, {}],
  [/^\/genre\/(movie|tv)\/list$/, language],
  [/^\/watch\/providers\/(movie|tv)$/, { ...language, watch_region: /^PL$/ }],
  [/^\/movie\/now_playing$/, { ...paged, region: /^PL$/ }],
  [/^\/tv\/on_the_air$/, { ...paged, timezone: /^Europe\/Warsaw$/ }],
  [/^\/search\/(movie|tv)$/, { ...paged, query: /^[^\x00-\x1f]{1,180}$/u }],
  [/^\/discover\/movie$/, { ...discover, 'primary_release_date.gte': date,
    'primary_release_date.lte': date, sort_by: /^(vote_average|primary_release_date)\.desc$/ }],
  [/^\/discover\/tv$/, { ...discover, 'first_air_date.gte': date,
    'first_air_date.lte': date, sort_by: /^(vote_average|first_air_date)\.desc$/ }]
]

function failure(status) {
  return Response.json({ error: status }, { status, headers: { 'Cache-Control': 'no-store' } })
}

export default {
  async fetch(request, env, ctx) {
    if (request.method !== 'GET') return failure(405)
    const url = new URL(request.url)
    if (url.search.length > 4096) return failure(414)
    const schema = routes.find(([pattern]) => pattern.test(url.pathname))?.[1]
    if (!schema) return failure(404)
    const params = new URLSearchParams()
    for (const [key, value] of url.searchParams) {
      if (!Object.hasOwn(schema, key) || params.has(key) || !schema[key].test(value)) return failure(400)
      params.set(key, value)
    }
    const search = url.pathname.startsWith('/search/')
    if (search && !params.get('query')?.trim()) return failure(400)
    if (url.pathname.startsWith('/discover/')) {
      params.set('include_adult', 'false')
      params.set('watch_region', 'PL')
      params.set('with_watch_monetization_types', 'flatrate|free|ads|rent|buy')
    }
    if (search) params.set('include_adult', 'false')
    if (!env.TMDB_API_KEY || !env.LIMIT) return failure(503)
    try {
      const ip = request.headers.get('CF-Connecting-IP') || 'unknown'
      if (!(await env.LIMIT.limit({ key: ip })).success) return failure(429)
      params.sort()
      const cacheKey = new Request(url.origin + url.pathname + '?' + params)
      const cache = search ? null : caches.default
      const hit = await cache?.match(cacheKey)
      if (hit) return hit

      const upstream = new URL('https://api.themoviedb.org/3' + url.pathname)
      params.set('api_key', env.TMDB_API_KEY)
      upstream.search = params.toString()
      const res = await fetch(upstream, {
        redirect: 'manual', headers: { Accept: 'application/json' },
        signal: AbortSignal.timeout(12000)
      })
      if (!res.ok) return failure([404, 429].includes(res.status) ? res.status : 502)
      if (!res.headers.get('content-type')?.includes('application/json')) return failure(502)
      const body = await res.text()
      if (body.includes(env.TMDB_API_KEY)) return failure(502)
      const result = new Response(body, { headers: {
        'Content-Type': 'application/json; charset=utf-8',
        'Cache-Control': search ? 'no-store' : 'public, max-age=600',
        'X-Content-Type-Options': 'nosniff'
      } })
      if (cache) ctx.waitUntil(cache.put(cacheKey, result.clone()).catch(() => {}))
      return result
    } catch {
      return failure(502)
    }
  }
}
