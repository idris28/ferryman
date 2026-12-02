package dev.ferryman;

import dev.ferryman.baseline.MavenBaselineRunner;
import dev.ferryman.bench.BenchRunner;
import dev.ferryman.bench.GitClones;
import dev.ferryman.cli.BenchCommand;
import dev.ferryman.cli.RunCommand;
import dev.ferryman.fix.FailureClasses;
import dev.ferryman.fix.FixLoop;
import dev.ferryman.llm.AnthropicModelClient;
import dev.ferryman.report.ReportGenerator;
import dev.ferryman.report.SummaryWriter;
import dev.ferryman.rewrite.OpenRewriteStage;
import dev.ferryman.runstore.RunStore;
import dev.ferryman.sandbox.SandboxConfig;
import dev.ferryman.sandbox.SandboxRunner;
import dev.ferryman.upgrade.UpgradePipeline;
import java.time.Clock;
import picocli.CommandLine;
import picocli.CommandLine.Command;
import picocli.CommandLine.Model.CommandSpec;
import picocli.CommandLine.ParameterException;
import picocli.CommandLine.Spec;

/**
 * Entry point of the {@code ferryman} command line tool.
 */
@Command(
        name = "ferryman",
        mixinStandardHelpOptions = true,
        versionProvider = Ferryman.VersionProvider.class,
        description = "Upgrades Spring Boot 3.5 Maven apps to Spring Boot 4.2.")
public final class Ferryman implements Runnable {

    @Spec
    CommandSpec spec;

    public static void main(String[] args) {
        System.exit(newCommandLine().execute(args));
    }

    /** Builds the command line with all subcommands wired to their real dependencies. */
    public static CommandLine newCommandLine() {
        SandboxRunner sandbox = new SandboxRunner(SandboxConfig.defaults());
        AnthropicModelClient model = new AnthropicModelClient();
        FailureClasses classes = FailureClasses.bundled();
        FixLoop fixLoop = new FixLoop(sandbox, model, classes, RunStore.defaultRoot());
        ReportGenerator reports = new ReportGenerator(new SummaryWriter(model));
        BenchRunner bench = new BenchRunner(
                (app, runStoreRoot) -> {
                    SandboxRunner appSandbox =
                            new SandboxRunner(SandboxConfig.defaults().withExcludedTests(app.excludeTests()));
                    return new UpgradePipeline(new MavenBaselineRunner(appSandbox), new OpenRewriteStage(appSandbox),
                            new FixLoop(appSandbox, model, classes, runStoreRoot), reports);
                },
                new GitClones("git", GitClones.defaultCache()),
                BenchRunner.defaultWorkRoot());
        return new CommandLine(new Ferryman())
                .addSubcommand(new RunCommand(new MavenBaselineRunner(sandbox), new OpenRewriteStage(sandbox), fixLoop,
                        reports))
                .addSubcommand(new BenchCommand(bench::run, Clock.systemDefaultZone()));
    }

    @Override
    public void run() {
        throw new ParameterException(spec.commandLine(), "Missing required subcommand");
    }

    static final class VersionProvider implements CommandLine.IVersionProvider {
        @Override
        public String[] getVersion() {
            String version = Ferryman.class.getPackage().getImplementationVersion();
            return new String[] {"ferryman " + (version == null ? "dev" : version)};
        }
    }
}
