import { cleanup, render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import type { Document, Result } from './api'
import { App } from './App'

let documents: Document[]
let questionReply: () => Response
const server = vi.fn<typeof fetch>()

beforeEach(() => {
  documents = [{ id: '1', title: 'Returns policy', passages: 2, createdAt: '2026-01-01T00:00:00Z' }]
  Element.prototype.scrollIntoView = vi.fn()
  server.mockReset().mockImplementation(async (url, init) => {
    if (url === '/api/questions') return questionReply()
    if (init?.method === 'POST') {
      const { title } = JSON.parse(init.body as string)
      documents = [...documents, { id: title, title, passages: 1, createdAt: '2026-01-01T00:00:00Z' }]
      return Response.json(documents.at(-1), { status: 201 })
    }
    if (init?.method === 'DELETE') {
      documents = documents.filter((d) => url !== `/api/documents/${d.id}`)
      return new Response(null, { status: 204 })
    }
    return Response.json(documents)
  })
  vi.stubGlobal('fetch', server)
})
afterEach(cleanup)

const passages = ['Returns policy', 'Shipping guide'].map((documentTitle, i) => ({
  documentId: String(i), documentTitle, content: `Content of ${documentTitle}`, score: 0.8 - i / 10,
}))

const reply = (result: Result) => (questionReply = () => Response.json(result))

async function askQuestion() {
  render(<App />)
  await userEvent.type(await screen.findByLabelText('Your question'), 'How long do refunds take?')
  await userEvent.click(screen.getByRole('button', { name: 'Ask' }))
}

test('shows an answer whose citations point to their sources', async () => {
  reply({ answer: { status: 'ANSWERED', parts: [{ text: 'Five days.', sources: [1] }] }, passages })
  await askQuestion()

  expect(await screen.findByText(/Five days\./)).toBeTruthy()
  await userEvent.click(screen.getByRole('button', { name: 'Show source 2' }))
  const sources = within(screen.getAllByRole('list').at(-1)!).getAllByRole('listitem')
  expect(sources.map((s) => s.getAttribute('aria-current'))).toEqual([null, 'true'])
  expect(sources[1].textContent).toContain('Content of Shipping guide')
})

test('explains why there is no written answer', async () => {
  reply({ answer: { status: 'PASSAGES_ONLY', parts: [] }, passages })
  await askQuestion()
  expect(await screen.findByText(/no AI key is set/)).toBeTruthy()
  expect(screen.getByText('Content of Returns policy')).toBeTruthy()
})

test('says when nothing matches', async () => {
  reply({ answer: { status: 'NO_MATCH', parts: [] }, passages: [] })
  await askQuestion()
  expect(await screen.findByText(/Nothing in your documents/)).toBeTruthy()
  expect(screen.queryByText('Sources')).toBeNull()
})

test('shows the message from the server when a question fails, and allows another try', async () => {
  questionReply = () => Response.json({ detail: 'Please try again in a minute.' }, { status: 503 })
  await askQuestion()
  expect((await screen.findByRole('alert')).textContent).toBe('Please try again in a minute.')
  expect(screen.getByRole<HTMLButtonElement>('button', { name: 'Ask' }).disabled).toBe(false)
})

test('uploads a file', async () => {
  render(<App />)
  const input = await screen.findByLabelText('Add text or Markdown files')
  await userEvent.upload(input, new File(['Some text'], 'notes.md', { type: 'text/markdown' }))

  expect(await screen.findByText('notes.md')).toBeTruthy()
  const upload = server.mock.calls.find(([, init]) => init?.method === 'POST')!
  expect(JSON.parse(upload[1]!.body as string)).toEqual({ title: 'notes.md', content: 'Some text' })
})

test('rejects an empty file without sending it', async () => {
  render(<App />)
  await userEvent.upload(
    await screen.findByLabelText('Add text or Markdown files'),
    new File([' '], 'empty.txt', { type: 'text/plain' }),
  )
  expect((await screen.findByRole('alert')).textContent).toBe('empty.txt is empty.')
  expect(server.mock.calls.some(([, init]) => init?.method === 'POST')).toBe(false)
})

test('removes the last document, then loads the samples', async () => {
  render(<App />)
  await userEvent.click(await screen.findByRole('button', { name: 'Remove Returns policy' }))
  expect(await screen.findByText('No documents yet.')).toBeTruthy()
  expect(screen.getByLabelText<HTMLInputElement>('Your question').disabled).toBe(true)

  await userEvent.click(screen.getByRole('button', { name: 'Load three sample documents' }))
  expect(await screen.findByText('Support handbook')).toBeTruthy()
  expect(screen.getByText('Shipping guide')).toBeTruthy()
})

test('says when the server cannot be reached', async () => {
  server.mockRejectedValue(new TypeError('failed'))
  render(<App />)
  expect((await screen.findByRole('alert')).textContent).toContain('could not be reached')
})
