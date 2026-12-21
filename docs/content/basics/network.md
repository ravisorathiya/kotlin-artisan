# Network

::: demo
PhotoCraft's More Apps card loads through this module. If PhotoCraft later fetches filters from a server, that's one Retrofit API and a `safeCall` in a repository.
:::

`:core:foundation:network` fetches data from a server: Retrofit, OkHttp, Gson and coroutines, set up once for every
module. `safeCall { }` runs a call on the IO dispatcher and gives an `ApiResult`: it never throws, retries timeouts
and server errors, and answers "no internet" at once. More Apps (the ads module) fetches through it.

```sh
artisan make:network     # make:app and make:ads write it too
```

## How it connects

```flow
Ads.init / Application --> Network.init(context, onError) // once: the HTTP cache, errors into logging
  --> Network.client // one OkHttpClient: 15 s timeouts, 10 MB cache, request log in debug builds
    --> Network.api<T>(baseUrl) // one Retrofit (Gson) per base URL, each service kept
      --> safeCall("tag") { api.call() } --> ApiResult.Success(data) | Failure(reason, error)
        --> "the repository maps it to the app's model (.map { })"
        --> "the ViewModel maps it to the screen's state"
More Apps --> MoreAppsApi --> safeCall --> "the feed" // POST index.php, account_name
```

## Use it

```kotlin
@Keep
data class QuoteDto(@SerializedName("text") val text: String? = null)

interface QuotesApi {
    @GET("quotes/today")
    suspend fun today(): QuoteDto
}

class QuotesRepository {
    suspend fun today(): ApiResult<String> =
        safeCall("Quotes.today") { Network.api<QuotesApi>("https://api.example.com/").today() }.map { it.text.orEmpty() }
}

// the ViewModel: onStart() runs the first time the screen shows
override suspend fun onStart() {
    _state.value = when (val r = repository.today()) {
        is ApiResult.Success -> State.Ready(r.data)
        is ApiResult.Failure -> State.Error(r.reason)   // NoInternet, Timeout, Http(code), Parse, Io, Unknown
    }
}
```

| `reason` | Tried again | Typical message |
|---|---|---|
| `NoInternet` | no (not tried at all) | No internet |
| `Timeout`, `Io`, `Http(5xx)` | twice, after 0.5 s and 1 s | Try again |
| `Http(4xx)`, `Parse` | no | a bug: fix the request or the response class |

## Release builds

The module's `consumer-rules.pro` keeps what Retrofit, Gson and OkHttp need, so every app that uses it gets those
rules. Your response classes need `@Keep` and `@SerializedName` on each field: R8 renames fields, and Gson reads
them by name. Try a release build on a phone: `artisan make:apk --release --install`.

## Rules

- One client: `Network.api<T>(baseUrl)`, never a `Retrofit.Builder()` or `OkHttpClient()` of your own.
- Calls in `viewModelScope` / `lifecycleScope`, never `GlobalScope` or `runBlocking`.
- Don't catch `CancellationException`.
- Don't log a failure again: `safeCall` sent it to `logging` already.
- Agents: the `network` skill (`artisan install:skills`).
