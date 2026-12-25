# Swap a driver

::: tip The code on top stays. One line changes the layer below.
A **driver** is the class that does the real work behind an interface: which store takes the payment, which database
keeps the photos. Wire every driver the same way, and swapping one never touches a screen.
:::

## The idea, from Laravel

Laravel is a web framework with the batteries included: cache, queues, mail and file storage come with it, each behind
one simple call. Your code says `Cache::get('user')`. It doesn't say where the cache lives. That's one line of config,
so you can start on the database and move to Redis later (once Redis is set up), and your code stays as it was.

An artisan app has the same two parts, [the config folder](#/architecture/configuration) and
[the container](#/architecture/container), so you can wire yours like this too:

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

## The one way to do it

Say PhotoCraft sells a Pro version. Today Google Play takes the money, but next year it may be RevenueCat. artisan doesn't generate payments, so this code is yours. The places it goes are
the ones every artisan app has. It needs the multi-module app (`:domain` and `:data`, from `make:app --multi`).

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

A ViewModel takes `Payments` in its constructor and never learns which one it got. From now on, this is the whole swap:

```kotlin title="config/.../billing.kt" diff
  object BillingConfig {
-     val DRIVER = PaymentDriver.PLAY
+     val DRIVER = PaymentDriver.REVENUE_CAT
```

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

## Why it scales

- **There is no driver library.** Nothing from artisan is added to your build. It's a convention: four places, plain
  Kotlin, all of it yours. Want one part different? Change that file.
- **The tenth driver is wired like the first.** Interface, class, config line, binding. A teammate or an agent who has
  seen one can add the next.
- **A mistake shows up at build time.** Add a value to the enum, and `when` won't compile until it has a branch.
- **Tests need no SDK.** Pass a fake `Payments` to the ViewModel.
- **Don't keep what you don't use.** Both SDKs are in the build while both classes are. Once you've settled, delete the
  other driver and its dependency.

One driver and no plan for a second? Skip the config line and the `when`, and bind the class:
`singleton<Payments> { PlayPayments(app) }`. Keep the interface; you can add the rest the day you need it.

## Takeaways

- Four steps, always the same: an interface in `:domain`, a class per driver in `:data`, a line in `:config`, a binding
  in the provider.
- An SDK's types stay inside its driver.
- The code swap is one line. Users' data and store accounts are a plan of their own.
