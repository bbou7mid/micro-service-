import { useRef } from 'react'
import { Trash2, TriangleAlert } from 'lucide-react'

export default function ConfirmButton({ label = 'Supprimer', question, detail = 'Cette action est définitive.', disabled, onConfirm }) {
    const dialog = useRef(null)
    const close = () => dialog.current.close()

    return (
        <>
            <button type="button" className="quiz-button light danger" disabled={disabled} onClick={() => dialog.current.showModal()}>
                <Trash2 size={16} /> {label}
            </button>
            {/* un clic en dehors de la fenêtre la ferme */}
            <dialog ref={dialog} className="dialog" onClick={(e) => e.target === dialog.current && close()}>
                <div className="dialog-body">
                    <span className="dialog-icon"><TriangleAlert size={24} /></span>
                    <h2>{question}</h2>
                    <p>{detail}</p>
                    <div className="dialog-actions">
                        <button type="button" className="quiz-button light" onClick={close}>Annuler</button>
                        <button type="button" className="quiz-button danger-full" onClick={() => { close(); onConfirm() }}>
                            {label}
                        </button>
                    </div>
                </div>
            </dialog>
        </>
    )
}
