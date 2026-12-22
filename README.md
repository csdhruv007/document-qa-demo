# Ask your documents

Upload text files, ask a question in plain language, and get an answer that links every statement to the passage it came from. Built with **React 19, TypeScript, Java 21, Spring Boot 4, PostgreSQL and Claude**.

This is a demo of retrieval-augmented generation (RAG): the app first finds the relevant passages, then asks an AI model to answer from those passages only.

## How it works

```mermaid
flowchart LR
    Files -->|split into passages| Embed[Embedding model, in the app]
    Embed --> DB[(PostgreSQL)]
    Question --> Search[Find the closest passages]
    DB --> Search
    Search -->|nothing close enough| None[Say so, no AI call]
    Search -->|up to 4 passages| Claude
    Claude -->|answer + citations| React[React app]
```

| Problem | Solution | Code |
|---|---|---|
| People use different words than the document | Search by meaning with embeddings, computed inside the app at no cost | `DocumentService` |
| AI models can make things up | Answers use only the passages found; if none is close enough, the model is not asked | `QuestionController` |
| Readers cannot check an answer | The Claude API's citations link each statement to its passage | `ClaudeAnswerGenerator`, `AnswerView.tsx` |
| An uploaded file may contain instructions for the model | The model is told to treat files as information, and has no tools it could misuse | `ClaudeAnswerGenerator` |
| The AI service is slow, busy or down | Timeout, automatic retries in the SDK, and a clear message for the user | `ClaudeAnswerGenerator` |
| Changing the AI provider | One small interface sits between the app and the model | `AnswerGenerator` |

## Run it

You need Java 21 and Node 22. This starts a temporary PostgreSQL for you:

```bash
npm --prefix web ci && npm --prefix web run build
./gradlew bootTestRun
```

Open http://localhost:8080 and choose **Load three sample documents**.

Without an API key, the app shows the matching passages. For written answers, set `ANTHROPIC_API_KEY` before starting it. Each question then makes one paid API call. `ANSWER_MODEL` changes the model (default `claude-opus-5-6`).

Or with Docker:

```bash
docker compose up --build
```

To work on the front end with live reload, keep the back end running and use `npm --prefix web run dev`.

## Tests

```bash
./gradlew test
npm --prefix web test
```

The back-end tests use a real PostgreSQL and the real embedding model. The Claude client is tested against a local stand-in for the API, so tests need no key and cost nothing.

## Limits

- Text and Markdown files only, up to 200,000 characters each.
- The embedding model is small and works best in English. It can miss a match when the wording is very different: "My package never showed up" does not find the sample passage about parcels that have not arrived.
- Every question is compared with every passage. For large collections, use pgvector with an index.
- There is no login or rate limit. Add both before putting it on the internet, because every question can cost money.

Built with AI assistance.
