# deps:outdated / deps:update

Version: 0.31.0
Workflow: v_0_17
Summary: `deps:outdated` / `deps:update`
Status: `[ ]`

- Move the catalog/version helpers from AnalyticsModule.kt to commands/Deps.kt (`tomlEntries`, `catalogVersion`,
  `bumpCatalogVersion`, `refUses`, `detachVersion`, `stableVersions`, `minorStepDowns`, `aarMetadataProblem`,
  `googleMavenMetadata`, `fetchBody`).
- `deps:outdated`: lib / current / latest stable / source; catalog and hardcoded `"g:a:v"`.
- `deps:update [lib|--all]`: bump, `checkDebugAarMetadata` + compile, step down what needs a newer compileSdk.
  Shared version refs are never moved. Log the change in the `:ai` workflow overview when it exists.
