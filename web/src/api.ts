export interface Document {
  id: string
  title: string
  passages: number
  createdAt: string
}

export interface Passage {
  documentId: string
  documentTitle: string
  content: string
  score: number
}

export interface Answer {
  status: 'ANSWERED' | 'PASSAGES_ONLY' | 'NO_MATCH' | 'DECLINED'
  /** `sources` are positions in the list of passages, starting at 0. */
  parts: { text: string; sources: number[] }[]
}

export interface Result {
  answer: Answer
  passages: Passage[]
}

async function request<T>(path: string, method = 'GET', body?: unknown): Promise<T> {
  let response: Response
  try {
    response = await fetch(path, {
      method,
      headers: body ? { 'Content-Type': 'application/json' } : undefined,
      body: body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new Error('The server could not be reached. Check that it is running.')
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null)
    throw new Error(problem?.detail ?? 'Something went wrong. Please try again.')
  }
  return response.status === 204 ? (undefined as T) : response.json()
}

export const listDocuments = () => request<Document[]>('/api/documents')
export const addDocument = (title: string, content: string) =>
  request<Document>('/api/documents', 'POST', { title, content })
export const deleteDocument = (id: string) => request<void>(`/api/documents/${id}`, 'DELETE')
export const ask = (question: string) => request<Result>('/api/questions', 'POST', { question })
