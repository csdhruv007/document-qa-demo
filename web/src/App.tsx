import { useEffect, useState } from 'react'
import { type Document, listDocuments } from './api'
import { Documents } from './Documents'
import { Questions } from './Questions'

export function App() {
  const [documents, setDocuments] = useState<Document[]>()
  const [error, setError] = useState<string>()

  useEffect(() => {
    listDocuments().then(setDocuments, (e: Error) => setError(e.message))
  }, [])

  return (
    <>
      <header>
        <h1>Ask your documents</h1>
        <p>Add text files, ask a question, and see exactly where each answer comes from.</p>
      </header>
      {error && <p role="alert">{error}</p>}
      {documents && (
        <main>
          <Documents documents={documents} onChange={setDocuments} />
          <Questions hasDocuments={documents.length > 0} />
        </main>
      )}
    </>
  )
}
