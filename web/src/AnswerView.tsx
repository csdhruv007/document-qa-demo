import { Fragment, useState } from 'react'
import type { Result } from './api'

const NOTES = {
  PASSAGES_ONLY: 'Written answers are off because no AI key is set. These passages match your question best.',
  NO_MATCH: 'Nothing in your documents is about this question.',
  DECLINED: 'The AI model declined to answer this question. These are the passages it was given.',
}

export function AnswerView({ question, result: { answer, passages } }: { question: string; result: Result }) {
  const [selected, setSelected] = useState<number>()

  function show(source: number) {
    setSelected(source)
    document.getElementById(`source-${source}`)?.scrollIntoView({ behavior: 'smooth', block: 'nearest' })
  }

  return (
    <article>
      <h3>{question}</h3>
      {answer.status === 'ANSWERED' ? (
        <p className="answer">
          {answer.parts.map((part, i) => (
            <Fragment key={i}>
              {part.text}
              {part.sources.map((source) => (
                <button
                  key={source}
                  type="button"
                  className="citation"
                  aria-label={`Show source ${source + 1}`}
                  onClick={() => show(source)}
                >
                  {source + 1}
                </button>
              ))}
            </Fragment>
          ))}
        </p>
      ) : (
        <p className="muted">{NOTES[answer.status]}</p>
      )}
      {passages.length > 0 && (
        <>
          <h4>Sources</h4>
          <ol className="sources">
            {passages.map((passage, i) => (
              <li key={i} id={`source-${i}`} aria-current={selected === i || undefined}>
                <strong>
                  {i + 1}. {passage.documentTitle}
                </strong>
                <small>{Math.round(passage.score * 100)}% similar</small>
                <p>{passage.content}</p>
              </li>
            ))}
          </ol>
        </>
      )}
    </article>
  )
}
