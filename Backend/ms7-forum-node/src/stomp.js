// Protocole STOMP 1.2 : COMMANDE, en-tetes, ligne vide, contenu, octet nul.

const ESCAPE = { '\\': '\\\\', '\n': '\\n', '\r': '\\r', ':': '\\c' }
const UNESCAPE = { '\\\\': '\\', '\\n': '\n', '\\r': '\r', '\\c': ':' }

export function buildFrame(command, headers = {}, body = '') {
  const lines = Object.entries(headers)
    .map(([key, value]) => `${key}:${command === 'CONNECTED' ? value : String(value).replace(/[\\\n\r:]/g, (c) => ESCAPE[c])}`)
  return `${[command, ...lines].join('\n')}\n\n${body}\0`
}

/** Rend les trames d'un message WebSocket ; un simple retour a la ligne est un signal de vie. */
export function parseFrames(data) {
  const frames = []
  let rest = data
  for (;;) {
    while (rest[0] === 0x0a || rest[0] === 0x0d) rest = rest.subarray(1)
    if (!rest.length) return frames
    const separator = /\r?\n\r?\n/.exec(rest.toString('latin1'))
    if (!separator) throw new Error('Invalid STOMP frame')
    const [command, ...lines] = rest.subarray(0, separator.index).toString('utf8').split(/\r?\n/)
    const headers = {}
    for (const line of lines) {
      const colon = line.indexOf(':')
      if (colon < 1) throw new Error('Invalid STOMP header')
      const clean = (text) => (command === 'CONNECT' ? text : text.replace(/\\[\\nrc]/g, (s) => UNESCAPE[s]))
      const key = clean(line.slice(0, colon))
      if (!Object.hasOwn(headers, key)) headers[key] = clean(line.slice(colon + 1)) // la premiere valeur compte
    }
    const start = separator.index + separator[0].length
    const length = headers['content-length']
    const end = length === undefined ? rest.indexOf(0, start) : start + Number(length)
    if (!(end >= start) || rest[end] !== 0) throw new Error('Invalid STOMP frame')
    frames.push({ command, headers, body: rest.subarray(start, end).toString('utf8') })
    rest = rest.subarray(end + 1)
  }
}
