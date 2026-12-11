/** Découpe un texte en morceaux normaux et en gras (**texte**), sans HTML brut. */
function inline(text) {
  return text.split(/(\*\*[^*]+\*\*)/g).filter(Boolean).map((part, index) =>
    part.startsWith('**') && part.endsWith('**')
      ? <strong key={index}>{part.slice(2, -2)}</strong>
      : part,
  )
}

/**
 * Affiche la reponse du coach : lignes « - » en liste, **gras**, « Conseil : » mis en valeur.
 * Le texte vient de l'IA : il n'est jamais injecte comme HTML.
 */
export default function CoachMessage({ text }) {
  const blocks = []
  for (const raw of text.split('\n')) {
    const line = raw.trim()
    if (!line) continue
    const item = line.match(/^[-•*]\s+(.*)$/)
    const last = blocks[blocks.length - 1]
    if (item) {
      if (last?.type === 'list') last.items.push(item[1])
      else blocks.push({ type: 'list', items: [item[1]] })
    } else if (/^conseil\s*:/i.test(line)) {
      blocks.push({ type: 'tip', text: line.replace(/^conseil\s*:\s*/i, '') })
    } else {
      blocks.push({ type: 'p', text: line })
    }
  }
  return (
    <div className="bubble coach">
      {blocks.map((block, index) => {
        if (block.type === 'list') {
          return <ul key={index}>{block.items.map((entry, i) => <li key={i}>{inline(entry)}</li>)}</ul>
        }
        if (block.type === 'tip') {
          return <p key={index} className="coach-tip"><span aria-hidden="true">💡</span> <strong>Conseil :</strong> {inline(block.text)}</p>
        }
        return <p key={index}>{inline(block.text)}</p>
      })}
    </div>
  )
}
