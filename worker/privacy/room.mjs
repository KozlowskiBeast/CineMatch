export class Refused extends Error {
  constructor(status = 400) { super('Request refused'); this.status = status }
}
export function check(value, code) { if (!value) throw new Refused(code) }
function player(value) {
  check(typeof value === 'string' && value.trim().length && value.length <= 24)
  return value.trim()
}
function cards(deck) {
  check(Array.isArray(deck) && deck.length >= 1 && deck.length <= 30)
  const keys = new Set()
  const clean = deck.map(p => {
    check(p && ['MOVIE','TV'].includes(p.type) && Number.isInteger(p.id) && p.id > 0 && p.id <= 2147483647)
    check(typeof p.title === 'string' && p.title.trim() && p.title.length <= 200)
    check(p.poster == null || (typeof p.poster === 'string' && /^\/[a-zA-Z0-9_.-]{1,250}$/.test(p.poster)))
    check(Number.isFinite(p.rating) && p.rating >= 0 && p.rating <= 10)
    keys.add(p.type + p.id)
    return { id:p.id,type:p.type,title:p.title,poster:p.poster ?? null,rating:p.rating }
  })
  check(keys.size === clean.length && JSON.stringify(clean).length <= 16000)
  return clean
}
function finish(room) {
  const values = Object.values(room.ballots)
  if (room.result !== null || values.length < 2 || values.some(v => v.length !== room.deck.length)) return
  const required = room.majority ? Math.ceil(values.length * 7 / 10) : values.length
  room.result = room.deck.flatMap((_,i) => values.filter(v => v[i] === '1').length >= required ? [i] : [])
  room.ballots = {}
}
// A public snapshot is always constructed from an explicit allowlist.
export function view(r) {
  const { owner, names, number, started, majority, expires, result, deck } = r
  const progress = Object.fromEntries(Object.keys(names).map(id =>
    [id, result === null ? r.ballots[id].length : deck.length]))
  return { owner,names,number,started,majority,expires,progress,
    deck:JSON.stringify(deck),result:result === null ? null : JSON.stringify(result) }
}
export function change(previous,id,cmd,now) {
  check(/^[A-Za-z0-9]{10,128}$/.test(id))
  const action = cmd.action
  if (action === 'create') {
    check(!previous || previous.expires <= now,409)
    check(typeof cmd.majority === 'boolean')
    return {owner:id,names:{[id]:player(cmd.name)},ballots:{[id]:''},number:1,started:false,
      majority:cmd.majority,deck:cards(cmd.deck),expires:now+7200000,result:null}
  }
  check(previous && previous.expires > now,403)
  const r = structuredClone(previous)
  const member = Object.hasOwn(r.names,id)
  const count = Object.keys(r.names).length
  if (action === 'join') {
    if (member) return r
    check(!r.started && count < 10,403)
    r.names[id] = player(cmd.name)
    r.ballots[id] = ''
    return r
  }
  check(member && cmd.expires === r.expires && cmd.number === r.number,403)
  if (action === 'vote') {
    check(r.started && r.result === null && count >= 2 && typeof cmd.yes === 'boolean')
    check(cmd.index === r.ballots[id].length && cmd.index < r.deck.length,409)
    r.ballots[id] += cmd.yes ? '1' : '0'
    finish(r)
  } else if (action === 'leave') {
    check(id !== r.owner)
    delete r.names[id]
    delete r.ballots[id]
    if (r.started) finish(r)
  } else {
    check(id === r.owner,403)
    if (action === 'close') return null
    if (action === 'start') {
      check(!r.started && count >= 2)
      r.started = true
    } else {
      check(action === 'replay' && r.result !== null && count >= 2)
      const next = cards(cmd.deck)
      check(next.length === r.deck.length && JSON.stringify(next) !== JSON.stringify(r.deck))
      r.deck = next
      r.number++
      r.result = null
      r.ballots = Object.fromEntries(Object.keys(r.names).map(uid => [uid,'']))
    }
  }
  return r
}
