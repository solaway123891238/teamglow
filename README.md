# TeamGlow

Push this folder to a GitHub repo. The Actions tab builds the jar (download it from the run, under Artifacts).

To publish a release: `git tag v2.1.0 && git push origin v2.1.0`.
In game, open the TeamGlow menu, GitHub tab, enter `owner/repo` and press Check.

Auto update: each new tag builds a release, and installed copies download it at startup and install it when the game closes. Use one public repo per mod.
