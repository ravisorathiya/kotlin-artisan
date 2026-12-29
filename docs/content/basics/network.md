# Network

::: demo
PhotoCraft's More Apps card loads through this module. If PhotoCraft later fetches filters from a server, that's one Retrofit API and a `safeCall` in a repository.
:::

::: picture
You send a message. It gets its ticks, or a red mark that says it didn't go. The one thing you can't stand is not knowing.
:::

A plain request has no red mark. No internet, a slow server, an answer you didn't expect: each one is an exception, and each one
crashes the app if you miss it. `:core:foundation:network` always gives you an answer. It sets up Retrofit, OkHttp and Gson once for
every module, and wraps each call in `safeCall { }`: you get the data, or the reason, and never an exception. `make:app` and `make:ads` already write it. In
any other project, add it with:

```live
make:network
```

## How it connects

```story in order
A screen needs something | Its ViewModel asks the repository. | repository.today()
The repository makes the call | One client and one Retrofit per address, made once and kept. | Network.api<QuotesApi>(baseUrl)
Something goes wrong, maybe | No internet is answered at once. A timeout or a server error is tried again, twice. | safeCall("Quotes.today") { }
You always get an answer | Never an exception. | ApiResult.Success · Failure
The screen shows it | Data, or a message that says what to do. | _state.value = ...
```

## Use it

Let's follow one call from the server to the screen: a quote of the day. First, describe what the server sends and where
to ask for it. This is plain Retrofit, with nothing from artisan in it yet:

```kotlin
@Keep
data class QuoteDto(@SerializedName("text") val text: String? = null)

interface QuotesApi {
    @GET("quotes/today")
    suspend fun today(): QuoteDto
}
```

Notice that `text` can be null. A server can leave a field out, and Gson won't complain when it does, so the class says
it openly.

Next, a repository makes the call. This is where `safeCall` comes in:

```kotlin {4-6}
class QuotesRepository {
    private val api get() = Network.api<QuotesApi>("https://api.example.com/")

    suspend fun today(): ApiResult<String> =
        safeCall("Quotes.today") { api.today() }
            .map { it.text.orEmpty() }
}
```

`Network.api` makes the service the first time and hands back the same one after that, so there's nothing to store.
`safeCall` moves the work to the IO dispatcher and returns an `ApiResult`. `map` changes the data and leaves a failure
as it is, so the null stops here and the rest of the app sees a `String`.

What does the ViewModel do with an `ApiResult`? It has two shapes, so `when` covers both, and the compiler tells you if
you forget one:

```kotlin
override suspend fun onStart() {
    _state.value = when (val r = repository.today()) {
        is ApiResult.Success -> State.Ready(r.data)
        is ApiResult.Failure -> State.Error(r.reason)
    }
}
```

There's no `try` and no loading call in the Activity: [`onStart()`](#/basics/screens) runs by itself when the screen
shows. What's left is telling the user what went wrong, and `reason` says which message fits:

| `reason` | Tried again | Typical message |
|---|---|---|
| `NoInternet` | No (not tried at all) | No internet |
| `Timeout`, `Io`, `Http(5xx)` | Twice, after 0.5 s and 1 s | Try again |
| `Http(4xx)`, `Parse` | No | A bug: fix the request or the response class |

By the time you see a `Timeout`, two more tries have already failed, so a retry button is worth showing. A `Parse` never
fixes itself, so look at that one yourself. You'll find it in your logs, because `safeCall` reports its last failure
under the tag you gave it.

::: agent
Give it the address and what comes back. It writes the API, the classes and the repository:

```sh
artisan prompt gallery "load the photos from our API"
```
:::

## Release builds

Everything above works in debug. In release, R8 renames your classes and fields to save space, and Gson finds fields by
their name. A renamed field simply comes back empty, with no crash to warn you.

That's why `QuoteDto` has `@Keep`, and `@SerializedName` on its field. Every response class needs both. What Retrofit,
OkHttp and Gson need for themselves is already in the module's `consumer-rules.pro`, and every app that uses the module
gets those rules. To be sure, put a [release build](#/recipes/release) on a phone and open the screen:

```sh
artisan make:apk --release --install
```

## Rules

- Go through `Network.api<T>(baseUrl)`. A `Retrofit.Builder()` or `OkHttpClient()` of your own brings its own threads,
  sockets and cache.
- Call from `viewModelScope` or `lifecycleScope`, never `GlobalScope` or `runBlocking`. When the screen closes, its call
  is cancelled with it.
- Don't catch `CancellationException`: that's how the cancelling works.
- Don't log a failure again. `safeCall` already did.
- Working with an agent? The `network` skill teaches it these rules (`artisan install:skills`).

## From here

`QuotesRepository` is a class like any other, so the ViewModel shouldn't build it. Bind it once in
[the container](#/architecture/container), and every ViewModel takes it as a constructor parameter. To still have
yesterday's quote when there's no internet, keep it in a [Database](#/basics/database).
