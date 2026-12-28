# Swap a Driver

::: picture
You tap your phone to pay for a coffee. The café never asks which bank you have. Next month you change banks, and at the café you
still just tap.
:::

Your app works with outside companies too: a store that takes the money, a server that keeps the photos. The interface is the tap, and it
stays the same. The **driver** is the bank behind it.

## The problem

PhotoCraft sells a Pro version, and Google Play takes the money. The quick way is to call Google wherever you need it:

```kotlin title="Three files that know Google Play"
billing.launchBillingFlow(this, params)                                    // PaywallActivity.kt
billing.queryPurchasesAsync(params) { _, purchases -> restore(purchases) } // SettingsActivity.kt
if (purchase.purchaseState == Purchase.PurchaseState.PURCHASED) export()   // ExportViewModel.kt
```

Next year you want RevenueCat. Now it isn't "change the store". It's "change the paywall, the settings and the export", and test
all three with real purchases.

The export only wanted to know: *is this user Pro?*

## The line to remember

This is the whole change, once the store is a driver:

```kotlin title="config/.../billing.kt" diff
  object BillingConfig {
-     val DRIVER = PaymentDriver.PLAY
+     val DRIVER = PaymentDriver.REVENUE_CAT
```

There's no command for this one. artisan doesn't generate payments, so this code is yours. But the places it goes are the ones every
artisan app has already, and they're always the same.

Hear "we may change that one day"? Put a promise in front of it.

## What it adds

Four small pieces, and each has one purpose:

```story
The promise | What the app needs, in the app's own words. | interface Payments
The companies | One class each. The only place that knows an SDK. | PlayPayments · RevenueCatPayments
The switch | Which one is on. | BillingConfig.DRIVER
The wire | Joins the switch to the class. | singleton<Payments> { when (BillingConfig.DRIVER) { … } }
```

You know the last two: they're [the config folder](#/architecture/configuration) and [the container](#/architecture/container).

## How it connects

The screen says what it wants, and it never learns who does it:

```kotlin title="PaywallViewModel.kt"
if (payments.buy("pro")) _event.trySend(PaywallEvent.Bought)
```

If you know Laravel, you've seen this before. `Cache::get('user')` doesn't say where the cache lives either. One line of config
does. Here are both, side by side:

<div class="swap-row" role="img" aria-label="In Laravel, CACHE_STORE changes from database to redis and Cache::get stays the same. In an artisan app, DRIVER changes from PLAY to REVENUE_CAT and payments.buy stays the same.">
<div class="swap">
<p class="swap-name">Laravel (PHP)</p>
<div class="swap-part still"><small>your code, unchanged</small><code>Cache::get('user')</code></div>
<div class="swap-part"><small>one line in .env</small><span class="swap-flip"><code class="a">CACHE_STORE=database</code><code class="b">CACHE_STORE=redis</code></span></div>
<div class="swap-part"><small>the layer below</small><span class="swap-flip layer"><b class="a">Database</b><b class="b">Redis</b></span></div>
</div>
<div class="swap">
<p class="swap-name">An artisan app</p>
<div class="swap-part still"><small>your code, unchanged</small><code>payments.buy("pro")</code></div>
<div class="swap-part"><small>one line in config/billing.kt</small><span class="swap-flip"><code class="a">DRIVER = PLAY</code><code class="b">DRIVER = REVENUE_CAT</code></span></div>
<div class="swap-part"><small>the layer below</small><span class="swap-flip layer"><b class="a">Google Play Billing</b><b class="b">RevenueCat</b></span></div>
</div>
</div>

## Add as many as you like

The tenth driver is wired like the first, so whoever has seen one can add the next. An artisan app starts with a few
choices like this, one line each:

```story
How lists come in | Slide, pop, fade, or not at all. | LIST_STYLE = ListStyle.POP
What shows while a language ad loads | The radar, or nothing. | LOADER = LangLoader.NONE
Whose ads | Google's test ads, or yours. | LIVE_ADS = true
Who takes the money | Yours to write, below. | DRIVER = PaymentDriver.PLAY
```

## What you win

With one store and no plan for a second, call it `Payments` and stop there: `singleton<Payments> { PlayPayments(app) }`. No switch,
no `when`. The rest can wait for the day you need it:

| Later | The SDK in every screen | A driver |
|---|---|---|
| You change the store | Change every screen that sells | One new class, and one line |
| The SDK has a new version | Three files break | One file breaks |
| A test needs a Pro user | A real purchase | A fake `Payments` |
| Someone adds a third store | They copy a screen | The build stops until the `when` knows it |

It isn't a library either. Nothing from artisan is added to your build. It's four places and plain Kotlin, all of it yours.

## Write your first one

It needs the [multi-module](#/architecture/modules) app (`:domain` and `:data`, from `make:app --multi`).

::: steps

### Say what you need: an interface in `:domain`

Start with what the app wants, before you look at any SDK:

```kotlin title="domain/.../payments/Payments.kt"
interface Payments {
    suspend fun buy(productId: String): Boolean
    suspend fun restore(): Boolean
    suspend fun isPro(): Boolean
}
```

Use your app's words, never the SDK's. No `BillingClient`, no `Activity`: if an SDK's type is in the interface, the
next driver can't implement it.

### Write one class per driver in `:data`

Now the real work, one class for each store:

```kotlin title="data/.../payments/PlayPayments.kt"
class PlayPayments(private val app: Context) : Payments {
    // Google Play Billing lives here, and only here
}
```

```kotlin title="data/.../payments/RevenueCatPayments.kt"
class RevenueCatPayments(private val app: Context) : Payments {
    // RevenueCat lives here, and only here
}
```

A store's payment sheet needs the Activity on screen. Finding it is the driver's job, so it stays in these files.

### Name the choice: one line in `:config`

Two classes can do the job, so somewhere the app has to say which. That's a switch, and switches live in the config folder:

```kotlin title="config/.../billing.kt"
object BillingConfig {
    val DRIVER = PaymentDriver.PLAY

    enum class PaymentDriver { PLAY, REVENUE_CAT }
}
```

`:data` reads it, so it needs `implementation(project(":config"))` in its build file.

### Let the provider pick

The last piece joins the choice to the class. The provider reads the switch once, when something first asks for `Payments`:

```kotlin title="data/.../DataServiceProvider.kt" {6-9}
import com.demo.photocraft.config.BillingConfig
import com.demo.photocraft.config.BillingConfig.PaymentDriver

override fun register() {
    singleton<Payments> {
        when (BillingConfig.DRIVER) {
            PaymentDriver.PLAY -> PlayPayments(app)
            PaymentDriver.REVENUE_CAT -> RevenueCatPayments(app)
        }
    }
}
```

:::

A ViewModel takes `Payments` in its constructor, and that's it. Settled on one store? Delete the other class and its dependency:
both SDKs are in your app as long as both classes are.

## What a swap really takes

The code is one line. What sits behind it may need more, so plan for it:

| You swap | In the code | Outside the code |
|---|---|---|
| The language loader, the list motion, test or live ads | One line in `:config`, ready today | Your own ad units, for live ads |
| Payments | One line, once both drivers are written | Products set up with the new service, and past purchases still recognised |
| The database | One binding, and a new repository class | Users' saved data moved from the old database to the new one |
| The ad network | Not a one-line swap | The generated ads module is built on Google's SDK |

::: warning Keep Room behind the repository
`make:database` writes Room entities, and a repository may return them as they are. That's fine while you stay on Room.
If you may leave it one day, return plain data classes from `:domain` and convert inside the repository. Then only
`:data` knows about Room.
:::

## From here

The wire is a line in [the container](#/architecture/container), and the switch is a line in
[the config folder](#/architecture/configuration). Who owns all this code? You do: [Not a Library](#/architecture/not-a-library).
