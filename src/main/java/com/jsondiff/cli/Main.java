package com.jsondiff.cli;

import com.fasterxml.jackson.databind.JsonNode;
import com.jsondiff.core.DiffEngine;
import com.jsondiff.core.DiffOp;
import com.jsondiff.io.JsonReader;
import com.jsondiff.output.PatchRenderer;
import com.jsondiff.output.TextRenderer;

import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class Main {

    public static final String VERSION = "1.0.0";

    public static int run(String[] args) {
        if (args == null) {
            args = new String[0];
        }

        boolean patch = false;
        boolean quiet = false;
        boolean ignoreOrder = false;
        boolean color = false;
        boolean noColor = false;
        boolean compact = false;
        boolean help = false;
        boolean version = false;
        boolean summary = false;
        boolean optionsEnded = false;
        Set<String> ignoredPaths = new LinkedHashSet<>();
        List<String> ignoredPathFiles = new ArrayList<>();
        List<String> positional = new ArrayList<>();
        String outputFile = null;
        String basePath = "";
        int indent = 2;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            if (!optionsEnded && "--".equals(arg)) {
                optionsEnded = true;
                continue;
            }

            if (!optionsEnded && arg.startsWith("--ignore-file=")) {
                ignoredPathFiles.add(arg.substring(arg.indexOf('=') + 1));
                continue;
            }

            if (!optionsEnded && (arg.startsWith("--ignore=") || arg.startsWith("--ignore-path="))) {
                ignoredPaths.add(stripBom(arg.substring(arg.indexOf('=') + 1)));
                continue;
            }

            if (!optionsEnded && arg.startsWith("--output=")) {
                outputFile = arg.substring(arg.indexOf('=') + 1);
                continue;
            }

            if (!optionsEnded && (arg.startsWith("--base-path=") || arg.startsWith("--base=")
                    || arg.startsWith("--prefix=") || arg.startsWith("--path-prefix=")
                    || arg.startsWith("--root="))) {
                basePath = stripBom(arg.substring(arg.indexOf('=') + 1));
                continue;
            }

            if (!optionsEnded && arg.startsWith("--indent=")) {
                try {
                    indent = Integer.parseInt(arg.substring(arg.indexOf('=') + 1));
                } catch (NumberFormatException e) {
                    usage();
                    return 2;
                }
                if (indent < 0) {
                    usage();
                    return 2;
                }
                continue;
            }

            if (!optionsEnded) {
                switch (arg) {
                    case "--patch":
                        patch = true;
                        break;
                    case "--quiet":
                        quiet = true;
                        break;
                    case "--ignore-order":
                        ignoreOrder = true;
                        break;
                    case "--color":
                        color = true;
                        break;
                    case "--no-color":
                        noColor = true;
                        break;
                    case "--compact":
                        compact = true;
                        break;
                    case "--version":
                        version = true;
                        break;
                    case "--summary":
                    case "--count":
                    case "--stats":
                    case "--totals":
                        summary = true;
                        break;
                    case "--output":
                    case "-o":
                        if (i + 1 >= args.length) {
                            usage();
                            return 2;
                        }
                        outputFile = args[++i];
                        break;
                    case "--base-path":
                    case "--base":
                    case "--prefix":
                    case "--path-prefix":
                    case "--root":
                        if (i + 1 >= args.length) {
                            usage();
                            return 2;
                        }
                        basePath = stripBom(args[++i]);
                        break;
                    case "--ignore":
                    case "--ignore-path":
                        if (i + 1 >= args.length) {
                            usage();
                            return 2;
                        }
                        ignoredPaths.add(stripBom(args[++i]));
                        break;
                    case "--ignore-file":
                        if (i + 1 >= args.length) {
                            usage();
                            return 2;
                        }
                        ignoredPathFiles.add(args[++i]);
                        break;
                    case "--indent":
                        if (i + 1 >= args.length) {
                            usage();
                            return 2;
                        }
                        try {
                            indent = Integer.parseInt(args[++i]);
                        } catch (NumberFormatException e) {
                            usage();
                            return 2;
                        }
                        if (indent < 0) {
                            usage();
                            return 2;
                        }
                        break;
                    case "-h":
                    case "--help":
                        help = true;
                        break;
                    default:
                        positional.add(arg);
                        break;
                }
            } else {
                positional.add(arg);
            }
        }

        if (color && System.getenv("NO_COLOR") != null) {
            color = false;
        }
        if (noColor) {
            color = false;
        }

        if (version) {
            System.out.println("jsondiff " + VERSION);
            return 0;
        }
        if (help) {
            usage();
            return 0;
        }
        if (positional.size() != 2) {
            usage();
            return 2;
        }

        try {
            for (String ignoreFile : ignoredPathFiles) {
                for (String line : Files.readAllLines(Paths.get(ignoreFile), StandardCharsets.UTF_8)) {
                    String trimmed = stripBom(line);
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }
                    ignoredPaths.add(trimmed);
                }
            }

            if (positional.get(0).equals("-") && positional.get(1).equals("-")) {
                throw new IllegalArgumentException("cannot read standard input for both documents");
            }
            JsonNode left = JsonReader.read(positional.get(0));
            JsonNode right = JsonReader.read(positional.get(1));
            DiffEngine engine = new DiffEngine(ignoreOrder, ignoredPaths);
            List<DiffOp> ops = engine.diff(left, right, basePath);
            if (ops == null) {
                ops = new ArrayList<>();
            }

            if (quiet) {
                return ops.isEmpty() ? 0 : 1;
            }

            if ("-".equals(outputFile)) {
                outputFile = null;
            }

            PrintStream output = System.out;
            boolean closeOutput = false;
            if (outputFile != null) {
                Path outputPath = Paths.get(outputFile);
                Path parent = outputPath.toAbsolutePath().getParent();
                if (parent != null) {
                    Files.createDirectories(parent);
                }
                output = new PrintStream(new FileOutputStream(outputFile), true, StandardCharsets.UTF_8);
                closeOutput = true;
            }
            try {
                if (summary) {
                    long added = ops.stream().filter(op -> op.type == DiffOp.Type.ADD).count();
                    long removed = ops.stream().filter(op -> op.type == DiffOp.Type.REMOVE).count();
                    long changed = ops.stream().filter(op -> op.type == DiffOp.Type.REPLACE).count();
                    StringBuilder line = new StringBuilder();
                    line.append(ops.size()).append(ops.size() == 1 ? " difference" : " differences");
                    if (!ops.isEmpty()) {
                        line.append(" (")
                                .append(added).append(added == 1 ? " added" : " added")
                                .append(", ")
                                .append(removed).append(removed == 1 ? " removed" : " removed")
                                .append(", ")
                                .append(changed).append(changed == 1 ? " changed" : " changed")
                                .append(")");
                    }
                    output.println(line);
                } else if (patch) {
                    new PatchRenderer(JsonReader.mapper(), compact, indent).render(ops, output);
                } else {
                    new TextRenderer(JsonReader.mapper(), color).render(ops, output);
                }
            } finally {
                if (closeOutput) {
                    output.close();
                }
            }
            return ops.isEmpty() ? 0 : 1;
        } catch (Exception e) {
            System.err.println("error: " + e.getMessage());
            return 2;
        }
    }

    public static void main(String[] args) {
        System.exit(run(args));
    }

    private static void usage() {
        System.out.println("Usage: jsondiff [options] <left.json> <right.json>");
        System.out.println("Options:");
        System.out.println("  --patch          Output RFC 6902 JSON Patch");
        System.out.println("  --compact        Compact JSON Patch output (with --patch)");
        System.out.println("  --indent <n>     Indent pretty JSON Patch output by n spaces (default 2; 0 for single line)");
        System.out.println("  --quiet          Suppress output; exit code only");
        System.out.println("  --summary, --count, --stats, --totals");
        System.out.println("                   Print only a summary of difference counts");
        System.out.println("  --ignore-order   Treat arrays as unordered");
        System.out.println("  --color          Colorize text output");
        System.out.println("  --no-color       Disable colorized text output");
        System.out.println("  --output <file>, -o  Write output to a file instead of stdout (- for stdout)");
        System.out.println("  --base-path <path>, --base, --prefix, --path-prefix, --root");
        System.out.println("                   Prefix all JSON Pointer paths in the output (alias forms accepted)");
        System.out.println("  --ignore <path>  Ignore differences at or under a JSON Pointer path (repeatable; --ignore-path alias)");
        System.out.println("  --ignore-file <file>  Read ignore paths from a file (one per line, # comments)");
        System.out.println("  --version        Print version information and exit");
        System.out.println("  -h, --help       Show this help");
        System.out.println("Exit codes: 0 equal, 1 differences, 2 error");
    }

    private static String stripBom(String value) {
        if (value == null) {
            return null;
        }
        String result = value;
        if (result.startsWith("\uFEFF")) {
            result = result.substring(1);
        }
        result = result.trim();
        if (result.startsWith("\uFEFF")) {
            result = result.substring(1).trim();
        }
        return result;
    }
}
