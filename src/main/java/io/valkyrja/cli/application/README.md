# The CLI Application

## Introduction

`io.valkyrja.cli.application` boots a CLI application. It builds on the
[application component](../../application/README.md), which holds what the application of
every protocol shares: the base config, the bootstrap sequence, and the provider
hierarchy.

## Entry point

`entry.App` boots the application, and it runs the input handler:

```java
public final class OrdersCommand {

    public static void main(String[] args) {
        new App().run(new CliConfig(), args);
    }
}
```

A process runs one command, so there is no child application and no worker base.

`getInput()` builds the input from the arguments. Override it to change how the framework
reads them:

```java
public class WorkCommand extends App {

    @Override
    public InputContract getInput(CliConfigContract config, String[] args) {
        return InputFactory.fromGlobals(
                new String[] {"queue:work"},
                config.applicationName(),
                config.defaultCommandName());
    }
}
```

## Configuration

`data.contract.CliConfigContract` extends `ConfigContract`. It adds `applicationName`,
`defaultCommandName`, and one list for each CLI middleware stage.

`data.CliConfig` is the record that implements it. The no-argument constructor sets these
defaults:

| Property             | Default                           |
| :------------------- | :-------------------------------- |
| `applicationName`    | `valkyrja`                        |
| `defaultCommandName` | `list`                            |
| `providers`          | `CliApplicationComponentProvider` |
| Each middleware list | Empty                             |

The boot binds the config under `CliConfigContract` too:

```java
CliConfigContract config = container.getSingleton(CliConfigContract.class);
```

## The application

`kernel.Valkyrja` implements `kernel.contract.ApplicationContract`. The boot binds it
under the shared contract and under this one.

A component provider with CLI commands implements
`provider.contract.ComponentProviderContract`, which extends the shared contract.

Warning: a CLI application reads the commands of these providers only. It ignores the
`getCliProviders` of a provider that implements the shared contract alone, and it reports
no error.

`provider.CliApplicationComponentProvider` loads the application component, the CLI
interaction, middleware, routing and server components, and the log component. It loads no
HTTP component. A command that reads HTTP boots the HTTP application with the HTTP config of
your application, and it resolves the service from the container of that application:

```java
import io.valkyrja.http.application.kernel.contract.ApplicationContract;
import io.valkyrja.http.routing.collection.contract.RouteCollectionContract;

ApplicationContract httpApp =
        new io.valkyrja.http.application.entry.App().app(new AppHttpConfig());

RouteCollectionContract routes =
        httpApp.getContainer().getSingleton(RouteCollectionContract.class);
```
