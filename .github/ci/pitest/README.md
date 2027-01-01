# PIT

PIT changes the compiled code in small ways and runs the tests against each change. A change that no
test notices is a surviving mutant, and it shows a gap that line coverage cannot show.

Name one component for each run:

```bash
.github/ci/pitest/run-component.sh log
```

The reports are in `.github/ci/pitest/build/<component>`. Open `index.html` to see each surviving
mutant beside its line.

`run-component.sh` states the environment variables that change a run.

Warning: PIT counts a timeout as a caught mutant. A busy computer causes false timeouts, so run
nothing heavy beside it, and read the timeouts in the report.
