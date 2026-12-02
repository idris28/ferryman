Test data for `LineEndingsTest`, from the first UpgradeBench run (2026-12-03):

- `ModelEntityDO.java` (all CRLF) and `ValidationHelper.java` (mixed CRLF and LF) are from
  [navikt/basta](https://github.com/navikt/basta) (MIT licence), as the OpenRewrite recipe left them
  (pinned commit 78df1c157e2c63744d7af033611c15aec32d80d5 plus Ferryman's stage 1).
- `*.attempt.diff` are the model's patches for them that `git apply` refused (outcome APPLY_FAILED), because the
  model writes LF.
