// Texte de l'assistant : seulement **gras**, *italique* et [titre](#/page). Le reste s'affiche tel quel, jamais en HTML.
const PARTS = /(\*\*[^*\n]+\*\*|(?<![\w*])\*[^*\s][^*\n]*\*(?![\w*])|\[[^\]\n]+\]\(#\/[\w/-]*\))/

export default function RichText({ text, onLink }) {
    return text.split(PARTS).map((part, i) => {
        const link = /^\[(.+)\]\((#\/[\w/-]*)\)$/.exec(part)
        if (link) return <a key={i} href={link[2]} onClick={onLink}><RichText text={link[1]} /></a>
        // un lien peut se trouver dans le gras
        const bold = /^\*\*(.+)\*\*$/.exec(part)
        if (bold) return <strong key={i}><RichText text={bold[1]} onLink={onLink} /></strong>
        const italic = /^\*([^*]+)\*$/.exec(part)
        return italic ? <em key={i}><RichText text={italic[1]} onLink={onLink} /></em> : part
    })
}
