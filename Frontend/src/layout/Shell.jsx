import { useState } from 'react'
import { GraduationCap, LogOut, Menu, X } from 'lucide-react'
import Avatar from '../common/Avatar'
import Toasts from '../common/Toasts'
import { ROLES } from '../common/format'
import { link } from '../common/router'
import Assistant from '../assistant/Assistant'
import { Bell, NotificationPanel } from '../notifications/Notifications'
import useNotifications from '../notifications/useNotifications'

export default function Shell({ account, pages, current, onNavigate, onLogout, children }) {
    const [open, setOpen] = useState(false)
    const notifications = useNotifications()
    const name = account.fullName || account.email

    return (
        <div className="shell">
            <a className="skip-link" href="#contenu" onClick={(e) => { e.preventDefault(); document.getElementById('contenu').focus() }}>
                Aller au contenu
            </a>

            <header className="topbar">
                <button type="button" className="icon-button" aria-label="Ouvrir le menu" aria-expanded={open} onClick={() => setOpen(true)}>
                    <Menu size={22} />
                </button>
                <span className="shell-brand"><GraduationCap size={22} /> PeerLearn</span>
                <Bell {...notifications} />
                <Avatar name={name} size={34} />
            </header>

            {open && <div className="shell-shade" onClick={() => setOpen(false)} />}

            <aside className={`sidebar ${open ? 'open' : ''}`}>
                <div className="sidebar-head">
                    <a className="shell-brand" href={link('home')} onClick={() => { setOpen(false); onNavigate() }}>
                        <span className="shell-logo"><GraduationCap size={22} /></span> PeerLearn
                    </a>
                    <Bell {...notifications} />
                    <button type="button" className="icon-button sidebar-close" aria-label="Fermer le menu" onClick={() => setOpen(false)}>
                        <X size={20} />
                    </button>
                </div>

                <nav className="sidebar-nav" aria-label="Menu principal">
                    {pages.map(({ key, label, icon: Icon }) => (
                        <a
                            key={key}
                            href={link(key)}
                            aria-current={current === key ? 'page' : undefined}
                            onClick={() => { setOpen(false); onNavigate() }}
                        >
                            <Icon size={20} /> {label}
                        </a>
                    ))}
                </nav>

                <div className="sidebar-user">
                    <Avatar name={name} />
                    <span className="sidebar-name">
                        <strong>{name}</strong>
                        <small>{ROLES[account.role] || account.role}</small>
                    </span>
                    <button type="button" className="icon-button" aria-label="Se déconnecter" title="Se déconnecter" onClick={onLogout}>
                        <LogOut size={18} />
                    </button>
                </div>
            </aside>

            <main id="contenu" className="shell-main" tabIndex={-1}>{children}</main>
            {notifications.open && <NotificationPanel {...notifications} />}
            <Assistant account={account} />
            <Toasts />
        </div>
    )
}
