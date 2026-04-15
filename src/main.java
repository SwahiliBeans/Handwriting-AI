import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class main {
    private static final int IMG_SIZE = 32;
    private static final int IN_SIZE = IMG_SIZE * IMG_SIZE;
    private static final int OUT_CLASS = 10;
    private static final int DEF_EPOCHS = 60;
    private static final int DEF_BATCH_SIZE = 16;
    private static final double DEF_LEARN_RATE = 0.02;
    private static final long DEF_SEED = 42L;
    public static void main(String[] args) throws IOException {
        Path dataPath = Path.of("optdigits-orig.windep");
        if (!Files.exists(dataPath)) {
            dataPath = Path.of("learning", "src", "optdigits-orig.windep");
        }
        if (!Files.exists(dataPath)) {
            dataPath = Path.of("src", "optdigits-orig.windep");
        }
        if (!Files.exists(dataPath)) {
            throw new IOException("Could not find optdigits-orig.windep in current directory or learning/src.");
        }

        List<Sample> samples = loadDataset(dataPath);
        if (samples.isEmpty()) {
            throw new IllegalStateException("No samples were loaded from dataset.");
        }
        Path outDir = dataPath.toAbsolutePath().getParent();
        boolean wroteEncodedFiles = writeEncodedTxtFiles(samples, outDir);

        Random splitRng = new Random(DEF_SEED);
        Collections.shuffle(samples, splitRng);

        int n = samples.size();
        int trainEnd = (int) (n * 0.70);
        int valEnd = (int) (n * 0.85);
        List<Sample> train = new ArrayList<>(samples.subList(0, trainEnd));
        List<Sample> val = new ArrayList<>(samples.subList(trainEnd, valEnd));
        List<Sample> test = new ArrayList<>(samples.subList(valEnd, n));
        System.out.println("Loaded samples: " + n);
        System.out.println("Split (training/validation/testing): " + train.size() + " / " + val.size() + " / " + test.size());
        if (wroteEncodedFiles) {
            System.out.println("Encoded files written: " + outDir.resolve("encoded-inputs.txt") + " and " + outDir.resolve("encoded-targets.txt"));
        } 
        else {
            System.out.println("Encoded files already exist. Skipping write.");
        }
        System.out.println();
        int[] hiddenOptions = {10, 100, 500};
        for (int hiddenSize : hiddenOptions) {
            System.out.println("========================================");
            System.out.println("Training network with hidden nodes: " + hiddenSize);
            NeuralNet net = new NeuralNet(IN_SIZE, hiddenSize, OUT_CLASS, DEF_SEED + hiddenSize);
            trainNetwork(net, train, val, DEF_EPOCHS, DEF_BATCH_SIZE, DEF_LEARN_RATE, DEF_SEED + hiddenSize);
            Evaluation trainEval = evaluate(net, train);
            Evaluation valEval = evaluate(net, val);
            Evaluation testEval = evaluate(net, test);
            System.out.printf("Final training accuracy:   %.2f%%%n", trainEval.accuracy * 100.0);
            System.out.printf("Final validation accuracy: %.2f%%%n", valEval.accuracy * 100.0);
            System.out.printf("Final testing accuracy:    %.2f%%%n", testEval.accuracy * 100.0);
            printresultsMatrix(testEval.resultsMatrix);
            System.out.println();
        }
    }

    private static List<Sample> loadDataset(Path dataPath) throws IOException {
        List<String> lines = Files.readAllLines(dataPath);
        List<String> dataLines = new ArrayList<>();
        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if (trimmed.matches("[01]{32}") || trimmed.matches("[0-9]")) {
                dataLines.add(trimmed);
            }
        }

        List<Sample> samples = new ArrayList<>();
        int idx = 0;
        while (idx + IMG_SIZE < dataLines.size()) {
            double[] input = new double[IN_SIZE];
            boolean validImage = true;
            for (int row = 0; row < IMG_SIZE; row++) {
                String rowBits = dataLines.get(idx + row);
                if (!rowBits.matches("[01]{32}")) {
                    validImage = false;
                    break;
                }
                for (int col = 0; col < IMG_SIZE; col++) {
                    input[row * IMG_SIZE + col] = (rowBits.charAt(col) == '1') ? 1.0 : 0.0;
                }
            }
            if (!validImage) {
                idx++;
                continue;
            }
            String labelLine = dataLines.get(idx + IMG_SIZE);
            if (!labelLine.matches("[0-9]")) {
                idx++;
                continue;
            }
            int label = Integer.parseInt(labelLine);
            samples.add(new Sample(input, label));
            idx += IMG_SIZE + 1;
        }
        return samples;
    }

    private static boolean writeEncodedTxtFiles(List<Sample> samples, Path outDir) throws IOException {
        Path inputPath = outDir.resolve("encoded-inputs.txt");
        Path targetPath = outDir.resolve("encoded-targets.txt");
        if (Files.exists(inputPath) && Files.exists(targetPath)) {
            return false;
        }

        List<String> inputLines = new ArrayList<>(samples.size());
        List<String> targetLines = new ArrayList<>(samples.size());

        for (Sample s : samples) {
            StringBuilder in = new StringBuilder();
            StringBuilder out = new StringBuilder();

            for (int i = 0; i < s.input.length; i++) {
                if (i > 0) {
                    in.append(' ');
                }
                in.append((int) s.input[i]);
            }
            for (int i = 0; i < s.target.length; i++) {
                if (i > 0) {
                    out.append(' ');
                }
                out.append((int) s.target[i]);
            }

            inputLines.add(in.toString());
            targetLines.add(out.toString());
        }

        Files.write(inputPath, inputLines);
        Files.write(targetPath, targetLines);
        return true;
    }



    private static void trainNetwork(NeuralNet net,List<Sample> train,List<Sample> val,int epochs,int batchSize,double learningRate,long seed) {
        Random rng = new Random(seed);
        List<Sample> shuffled = new ArrayList<>(train);
        for (int epoch = 1; epoch <= epochs; epoch++) {
            Collections.shuffle(shuffled, rng);
            for (int i = 0; i < shuffled.size(); i += batchSize) {
                int end = Math.min(i + batchSize, shuffled.size());
                net.trainBatch(shuffled.subList(i, end), learningRate);
            }
            double trainAcc = evaluate(net, train).accuracy;
            double valAcc = evaluate(net, val).accuracy;
            System.out.printf("Epoch %2d/%d - Training... (%.2f%%)  Validation Accuracy: %.2f%%%n",epoch, epochs, trainAcc * 100.0, valAcc * 100.0);
        }
    }

    private static Evaluation evaluate(NeuralNet net, List<Sample> data) {
        int[][] results = new int[OUT_CLASS][OUT_CLASS];
        int correct = 0;
        for (Sample sample : data) {
            int predicted = net.predict(sample.input);
            results[sample.label][predicted]++;
            if (predicted == sample.label) {
                correct++;
            }
        }
        return new Evaluation((double) correct / data.size(), results);
    }

    private static void printresultsMatrix(int[][] matrix) {
        System.out.println("Results matrix (rows = written number, columns = number guessed):");
        System.out.print("    ");
        for (int c = 0; c < OUT_CLASS; c++) {
            System.out.printf("%5d", c);
        }
        System.out.println();
        for (int r = 0; r < OUT_CLASS; r++) {
            System.out.printf("%2d: ", r);
            for (int c = 0; c < OUT_CLASS; c++) {
                System.out.printf("%5d", matrix[r][c]);
            }
            System.out.println();
        }
    }

    private static int argMax(double[] arr) {
        int bestIdx = 0;
        double bestVal = arr[0];
        for (int i = 1; i < arr.length; i++) {
            if (arr[i] > bestVal) {
                bestVal = arr[i];
                bestIdx = i;
            }
        }
        return bestIdx;
    }

    private static final class Sample {
        final double[] input;
        final int label;
        final double[] target;
        Sample(double[] input, int label) {
            this.input = input;
            this.label = label;
            this.target = new double[OUT_CLASS];
            this.target[label] = 1.0;
        }
    }

    private static final class Evaluation {
        final double accuracy;
        final int[][] resultsMatrix;
        Evaluation(double accuracy, int[][] resultsMatrix) {
            this.accuracy = accuracy;
            this.resultsMatrix = resultsMatrix;
        }
    }

    private static final class NeuralNet {
        private final int inputSize;
        private final int hiddenSize;
        private final int outputSize;
        private final double[][] w1;
        private final double[] b1;
        private final double[][] w2;
        private final double[] b2;
        NeuralNet(int inputSize, int hiddenSize, int outputSize, long seed) {
            this.inputSize = inputSize;
            this.hiddenSize = hiddenSize;
            this.outputSize = outputSize;
            this.w1 = new double[hiddenSize][inputSize];
            this.b1 = new double[hiddenSize];
            this.w2 = new double[outputSize][hiddenSize];
            this.b2 = new double[outputSize];
            Random rnd = new Random(seed);
            initWeights(w1, inputSize, rnd);
            initWeights(w2, hiddenSize, rnd);
        }
        int predict(double[] x) {
            ForwardPass fp = forward(x);
            return argMax(fp.output);
        }


        void trainBatch(List<Sample> batch, double learningRate) {
            double[][] gradW1 = new double[hiddenSize][inputSize];
            double[] gradB1 = new double[hiddenSize];
            double[][] gradW2 = new double[outputSize][hiddenSize];
            double[] gradB2 = new double[outputSize];

            for (Sample sample : batch) {
                ForwardPass fp = forward(sample.input);
                double[] deltaOut = new double[outputSize];
                for (int k = 0; k < outputSize; k++) {
                    deltaOut[k] = fp.output[k] - sample.target[k];
                }
                double[] deltaHidden = new double[hiddenSize];
                for (int h = 0; h < hiddenSize; h++) {
                    double sum = 0.0;
                    for (int k = 0; k < outputSize; k++) {
                        sum += w2[k][h] * deltaOut[k];
                    }
                    deltaHidden[h] = sum * fp.hidden[h] * (1.0 - fp.hidden[h]);
                }
                for (int k = 0; k < outputSize; k++) {
                    for (int h = 0; h < hiddenSize; h++) {
                        gradW2[k][h] += deltaOut[k] * fp.hidden[h];
                    }
                    gradB2[k] += deltaOut[k];
                }
                for (int h = 0; h < hiddenSize; h++) {
                    for (int i = 0; i < inputSize; i++) {
                        gradW1[h][i] += deltaHidden[h] * sample.input[i];
                    }
                    gradB1[h] += deltaHidden[h];
                }
            }


            double scale = learningRate / batch.size();
            for (int h = 0; h < hiddenSize; h++) {
                for (int i = 0; i < inputSize; i++) {
                    w1[h][i] -= scale * gradW1[h][i];
                }
                b1[h] -= scale * gradB1[h];
            }
            for (int k = 0; k < outputSize; k++) {
                for (int h = 0; h < hiddenSize; h++) {
                    w2[k][h] -= scale * gradW2[k][h];
                }
                b2[k] -= scale * gradB2[k];
            }
        }

        private ForwardPass forward(double[] x) {
            double[] hidden = new double[hiddenSize];
            for (int h = 0; h < hiddenSize; h++) {
                double sum = b1[h];
                for (int i = 0; i < inputSize; i++) {
                    sum += w1[h][i] * x[i];
                }
                hidden[h] = sigmoid(sum);
            }
            double[] logits = new double[outputSize];
            for (int k = 0; k < outputSize; k++) {
                double sum = b2[k];
                for (int h = 0; h < hiddenSize; h++) {
                    sum += w2[k][h] * hidden[h];
                }
                logits[k] = sum;
            }
            return new ForwardPass(hidden, softmax(logits));
        }


        private static void initWeights(double[][] weights, int fanIn, Random rnd) {
            double scale = Math.sqrt(2.0 / fanIn);
            for (double[] row : weights) {
                for (int j = 0; j < row.length; j++) {
                    row[j] = rnd.nextGaussian() * scale;
                }
            }
        }

        private static double sigmoid(double x) {
            return 1.0 / (1.0 + Math.exp(-x));
        }

        private static double[] softmax(double[] logits) {
            double max = Arrays.stream(logits).max().orElse(0.0);
            double[] exp = new double[logits.length];
            double sum = 0.0;
            for (int i = 0; i < logits.length; i++) {
                exp[i] = Math.exp(logits[i] - max);
                sum += exp[i];
            }
            for (int i = 0; i < exp.length; i++) {
                exp[i] /= sum;
            }
            return exp;
        }

        private static final class ForwardPass {
            final double[] hidden;
            final double[] output;
            ForwardPass(double[] hidden, double[] output) {
                this.hidden = hidden;
                this.output = output;
            }
        }
    }
}
