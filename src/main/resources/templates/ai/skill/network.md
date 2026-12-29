# Skill: fetch data from an API

Use it when a screen or a module needs data from a server: a new API, a new call, a response class, or a network
error on screen. The app has `:core:foundation:network` (package `<app>.network`). Every call goes through it:
one OkHttp client, one Retrofit per base URL, and `safeCall { }`, which never throws.

## 1. The pieces, in order

| Step | Where | What |
|---|---|---|
| 1. Response classes | the data layer (`:data`, or the feature's `data/`) | `@Keep data class`, `@SerializedName("json_name")` on every field, fields nullable or with defaults |
| 2. The API | next to them | `interface XApi { @GET("path") suspend fun get(...): XDto }`. Always `suspend` |
| 3. The repository | the data layer | `suspend fun x(): ApiResult<X> = safeCall("X.load") { Network.api<XApi>(BASE_URL).get() }.map { it.toModel() }` |
| 4. The ViewModel | the screen | `override suspend fun onStart() { _state.value = when (val r = repo.x()) { is ApiResult.Success -> ...; is ApiResult.Failure -> ... } }` (the first load, by itself; a retry calls the same `load()`) |
| 5. The screen | the Activity / Fragment | shows the state: loading, data, or a message for `r.reason` |

```kotlin
@Keep
data class QuoteDto(@SerializedName("text") val text: String? = null)

interface QuotesApi {
    @GET("quotes/today")
    suspend fun today(): QuoteDto
}

class QuotesRepository {
    suspend fun today(): ApiResult<String> =
        safeCall("Quotes.today") { Network.api<QuotesApi>(BASE_URL).today() }.map { it.text.orEmpty() }
}
```

A form POST (like More Apps): `@FormUrlEncoded @POST("index.php") suspend fun feed(@Field("account_name") a: String): FeedDto`.
A full URL from Remote Config: `@POST suspend fun feed(@Url url: String, ...)`.

## 2. Errors on screen

| `reason` | What happened | On screen |
|---|---|---|
| `NoInternet` | no connection when the call started (not tried) | "No internet" + a retry button |
| `Timeout` | no answer in 15 s, after 2 retries | "Try again" |
| `Http(code)` | 4xx: the request is wrong (not retried); 5xx: the server (retried) | a short message; log 4xx as a bug |
| `Parse` | the JSON doesn't fit the class | a short message; fix the DTO |
| `Io` / `Unknown` | the connection broke | "Try again" |

`safeCall` already logged the error (`Network.onError` -> `logging`). Don't log it a second time.

## Checklist

- [ ] Every response class: `@Keep`, `@SerializedName` on every field, nullable or defaulted fields.
- [ ] Every API function is `suspend`; the call is in `viewModelScope` / `lifecycleScope`.
- [ ] Through `safeCall`, and the screen shows each `Failure`.
- [ ] Tried in a **release** build (`artisan make:apk --release --install`): R8 breaks response classes without `@Keep`.

## Gotchas

- No `Retrofit.Builder()` or `OkHttpClient()` of your own: `Network.api<T>(baseUrl)` keeps one per base URL.
- No `GlobalScope`, no `runBlocking`: the call must stop when the screen goes.
- Don't catch `CancellationException` around a call (it's how the screen's scope stops it).
- A base URL ends with `/`; paths in `@GET` don't start with `/` (otherwise Retrofit drops the base URL's path).
- `http://` is blocked in release builds unless the host is allowed in the network security config: use `https://`.
- The request log (Logcat tag `OkHttp`) is in debug builds only.

## Connected

| | |
|---|---|
| Start from | `artisan prompt <screen> "load ... from our API"` |
| Commands | `artisan make:network`, `artisan list:bindings` |
| Prove it | `artisan check:health container`, and the screen in airplane mode |
| Next to it | [container.md](container.md), [r8_keep.md](r8_keep.md), [testing.md](testing.md) |
