import { Search } from 'lucide-react'

export default function SearchBox({ label, value, onChange }) {
    return (
        <label className="search-box">
            <Search size={18} aria-hidden="true" />
            <input type="search" aria-label={label} placeholder={label} value={value} onChange={(e) => onChange(e.target.value)} />
        </label>
    )
}
