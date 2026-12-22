import { type SubmitEvent, useState } from 'react'
import { ask, type Result } from './api'
import { AnswerView } from './AnswerView'

export function Questions({ hasDocuments }: { hasDocuments: boolean }) {
  const [question, setQuestion] = useState('')
  const [asked, setAsked] = useState('')
  const [result, setResult] = useState<Result>()
  const [error, setError] = useState<string>()
  const [busy, setBusy] = useState(false)

  async function submit(event: SubmitEvent) {
    event.preventDefault()
    const text = question.trim()
    if (!text || busy) return
    setBusy(true)
    setError(undefined)
    setResult(undefined)
    setAsked(text)
    try {
      setResult(await ask(text))
    } catch (e) {
      setError((e as Error).message)
    }
    setBusy(false)
  }

  return (
    <section aria-labelledby="question-heading">
      <h2 id="question-heading">Question</h2>
      <form onSubmit={submit}>
        <input
          aria-label="Your question"
          placeholder={hasDocuments ? 'For example: how long do refunds take?' : 'Add a document first'}
          maxLength={500}
          value={question}
          disabled={!hasDocuments}
          onChange={(event) => setQuestion(event.target.value)}
        />
        <button type="submit" disabled={!hasDocuments || busy || !question.trim()}>
          Ask
        </button>
      </form>
      <div aria-live="polite">
        {busy && <p className="muted">Reading your documents…</p>}
        {error && <p role="alert">{error}</p>}
        {result && <AnswerView question={asked} result={result} />}
      </div>
    </section>
  )
}
