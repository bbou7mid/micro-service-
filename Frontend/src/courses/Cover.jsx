import { BookOpen, CodeXml, Database, Globe, Network, ShieldCheck, Sigma } from 'lucide-react'

// Une couleur et une image par module, pour reconnaître un cours d'un coup d'œil.
const LOOKS = {
    'Programmation': [CodeXml, 0],
    'Mathématiques': [Sigma, 1],
    'Bases de données': [Database, 2],
    'Développement web': [Globe, 3],
    'Architecture distribuée': [Network, 4],
    'Outils et sécurité': [ShieldCheck, 5],
}

export default function Cover({ module = '', small }) {
    const [Icon, tone] = LOOKS[module] ?? [BookOpen, module.length % 6]
    return (
        <span className={`cover tone-${tone} ${small ? 'small' : ''}`} aria-hidden="true">
            {!small && <Icon className="cover-back" size={150} strokeWidth={1.25} />}
            <Icon size={small ? 20 : 28} />
        </span>
    )
}
