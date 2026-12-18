// Build tool only. Uses the protobuf schema from Kotlin 2.4.21, isolated from Gradle's own Kotlin.
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.jetbrains.kotlin.backend.common.serialization.proto.IrStatement;
import org.jetbrains.kotlin.protobuf.InvalidProtocolBufferException;

class RepairComposeJs {
    // SHA-256 of default/ir/bodies.knb and the number of missing returns in the published JS KLIB.
    private record Pin(String digest, int count) {}
    private static final Map<String, Pin> PINS = Map.of(
        "animation-core", new Pin("9773aafa0673977c80e9d12ee5f451e0ce5d96924652750be3c3e7faad512afc", 3),
        "foundation", new Pin("f9da09cdb9729a3e46bc169cf2ec73419ff47633ad2a8d97ae6609b072eef0c0", 5),
        "runtime", new Pin("e51e0b72fe82d6d9db7497af74eb2aceaeff500116563c47967f2653f15a35a0", 6),
        "ui", new Pin("27ebe7cd2d55069ab84433cc8b150766b88d1d5486553eb08798e9d48e3a7867", 7),
        "ui-text", new Pin("b48b3563df4ea3006ee3729b9e42b93f2cf4770db124db87f2814d273cf36ce4", 3)
    );

    public static void main(String[] args) throws Exception {
        Path output = Files.createDirectories(Path.of(args[0]));
        for (int i = 1; i < args.length; i++) {
            Path input = Path.of(args[i]);
            String name = input.getFileName().toString();
            Pin pin = PINS.get(name.replace("-js-1.7.3.klib", ""));
            if (pin == null) throw new IOException("Unsupported Compose JS input: " + name);
            try (var in = new ZipInputStream(Files.newInputStream(input));
                 var out = new ZipOutputStream(Files.newOutputStream(output.resolve(name)))) {
                int fixed = 0;
                for (ZipEntry entry; (entry = in.getNextEntry()) != null;) {
                    var copy = new ZipEntry(entry.getName());
                    copy.setTime(0);
                    out.putNextEntry(copy);
                    if (!entry.getName().equals("default/ir/bodies.knb")) {
                        in.transferTo(out);
                        continue;
                    }
                    byte[] data = in.readAllBytes();
                    byte[] hash = MessageDigest.getInstance("SHA-256").digest(data);
                    if (!HexFormat.of().formatHex(hash).equals(pin.digest())) {
                        throw new IOException("Unexpected IR in " + name + ". Recheck the Compose JS workaround.");
                    }
                    byte[][] files = decode(data);
                    for (int index = 0; index < files.length; index++) {
                        byte[][] bodies = decode(files[index]);
                        int changes = repairGetters(bodies);
                        if (changes != 0) files[index] = encode(bodies);
                        fixed += changes;
                    }
                    out.write(encode(files));
                }
                if (fixed != pin.count()) throw new IOException(name + ": unexpected repair count " + fixed);
                System.out.println(name + ": restored " + fixed + " atomic getter returns");
            }
        }
    }

    // AtomicFU's old JS lowering emitted "return atomicfu_*(..., { field }, setter)".
    // A bare GET_FIELD in a block body is discarded by the 2.4 linker. Give it an
    // explicit RETURN to the local getter, using the enclosing return's Nothing type.
    private static int repairGetters(byte[][] bodies) throws IOException {
        int fixed = 0;
        for (byte[] body : bodies) {
            IrStatement statement;
            try {
                statement = IrStatement.parseFrom(body);
            } catch (InvalidProtocolBufferException expressionBody) {
                // This table also holds expression bodies, which are not IrStatements.
                continue;
            }
            for (var child : statement.getBlockBody().getStatementList()) {
                var outer = child.getExpression();
                var op = outer.getOperationPre240();
                if (!op.hasReturn()) continue;
                var call = op.getReturn().getValue().getOperationPre240().getCall();
                var args = call.getMemberAccessPre240().getRegularArgumentList();
                if (args.size() < 2) continue;
                var getter = args.get(args.size() - 2).getExpression().getOperationPre240()
                    .getFunctionExpression().getFunction().getBase();
                if (!getter.hasBody()) continue;
                var block = IrStatement.parseFrom(bodies[getter.getBody()]);
                var statements = block.getBlockBody();
                if (statements.getStatementCount() != 1) continue;
                var read = statements.getStatement(0);
                if (!read.getExpression().getOperationPre240().hasGetField()) continue;
                var result = op.getReturn().toBuilder()
                    .setReturnTarget(getter.getBase().getSymbol()).setValue(read.getExpression());
                var expression = read.getExpression().toBuilder().setType(outer.getType())
                    .setOperationPre240(op.toBuilder().setReturn(result));
                bodies[getter.getBody()] = block.toBuilder().setBlockBody(statements.toBuilder()
                    .setStatement(0, read.toBuilder().setExpression(expression))).build().toByteArray();
                fixed++;
            }
        }
        return fixed;
    }

    // KLIB IR arrays contain a big-endian count, all entry sizes, then all payloads.
    private static byte[][] decode(byte[] data) {
        ByteBuffer buffer = ByteBuffer.wrap(data);
        byte[][] entries = new byte[buffer.getInt()][];
        for (int i = 0; i < entries.length; i++) entries[i] = new byte[buffer.getInt()];
        for (byte[] entry : entries) buffer.get(entry);
        return entries;
    }

    private static byte[] encode(byte[][] entries) {
        int length = 4;
        for (byte[] entry : entries) length += 4 + entry.length;
        ByteBuffer buffer = ByteBuffer.allocate(length).putInt(entries.length);
        for (byte[] entry : entries) buffer.putInt(entry.length);
        for (byte[] entry : entries) buffer.put(entry);
        return buffer.array();
    }
}
