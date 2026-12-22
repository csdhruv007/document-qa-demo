import { type ChangeEvent, useState } from 'react'
import { addDocument, deleteDocument, type Document, listDocuments } from './api'
import { samples } from './samples'

const MAX_CHARACTERS = 200_000

interface Props {
  documents: Document[]
  onChange: (documents: Document[]) => void
}

export function Documents({ documents, onChange }: Props) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string>()

  async function run(change: () => Promise<void>) {
    setBusy(true)
    setError(undefined)
    try {
      await change()
    } catch (e) {
      setError((e as Error).message)
    }
    // Also after a failure: with several files, the first ones may have been saved.
    await listDocuments().then(onChange, () => {})
    setBusy(false)
  }

  async function upload(event: ChangeEvent<HTMLInputElement>) {
    const input = event.target
    const files = [...(input.files ?? [])]
    await run(async () => {
      for (const file of files) {
        const content = await file.text()
        if (!content.trim()) throw new Error(`${file.name} is empty.`)
        if (content.length > MAX_CHARACTERS) throw new Error(`${file.name} is longer than 200,000 characters.`)
        await addDocument(file.name, content)
      }
    })
    input.value = '' // lets the same file be chosen again
  }

  const loadSamples = () =>
    run(async () => {
      for (const { title, content } of samples) await addDocument(title, content)
    })

  return (
    <section aria-labelledby="documents-heading">
      <h2 id="documents-heading">Documents</h2>
      <label className={busy ? 'upload busy' : 'upload'}>
        {busy ? 'Working…' : 'Add text or Markdown files'}
        <input type="file" accept=".txt,.md,text/plain,text/markdown" multiple disabled={busy} onChange={upload} />
      </label>
      {error && <p role="alert">{error}</p>}
      {documents.length === 0 ? (
        <div className="empty">
          <p>No documents yet.</p>
          <button type="button" className="secondary" disabled={busy} onClick={loadSamples}>
            Load three sample documents
          </button>
        </div>
      ) : (
        <ul className="documents">
          {documents.map((document) => (
            <li key={document.id}>
              <span>
                <strong>{document.title}</strong>
                <small>
                  {document.passages} {document.passages === 1 ? 'passage' : 'passages'}
                </small>
              </span>
              <button
                type="button"
                className="link"
                aria-label={`Remove ${document.title}`}
                disabled={busy}
                onClick={() => run(() => deleteDocument(document.id))}
              >
                Remove
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
