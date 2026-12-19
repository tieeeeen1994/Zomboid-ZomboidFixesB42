package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.classfile.instruction.ConstantInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * No car passes ~122 km/h (42.22.2; traced 2026-10-25 on 42.21, same code).
 *
 * BaseVehicle.updateVelocityMultiplier (every update of a vehicle, where its physics run: the driver's client, or
 * single player; never a server) scales the horizontal velocity of any wheeled vehicle above 34 m/s back to 34
 * (Bullet.setVehicleVelocityMultiplier), 34 - breakingSlowFactor while it drives through bushes and fences. 34 m/s is
 * 122.4 km/h, whatever the vehicle script's maxSpeed and whatever the server's SpeedLimit option (up to 150) say, so
 * a SpeedLimit above 122 and every faster modded car do nothing.
 *
 * The other limits stay: CarController cuts the engine at SpeedLimit on a client, engine force fades from the
 * script's maxSpeed to maxSpeed + 20 and is zero at 200 km/h. The server's speed anti-cheat (AntiCheatSpeed)
 * compares tiles per second (NetworkCharacterAI.SpeedChecker: distance x 1000 / ms) with the SpeedLimit number, so
 * its real limit is 3.6 x SpeedLimit km/h and a car held to SpeedLimit km/h can never trip it.
 *
 * Fix: the constant 34 becomes zfix.rt.VehicleSpeed.cap: the server's SpeedLimit on a client (never under 34), no cap
 * in single player, still 34 while breaking through objects. Driver's side only; the server and other players need
 * nothing (they are sent the car's real position and velocity).
 *
 * The server option SpeedLimit stops at 150 (ServerOptions: DoubleServerOption 10..150, setValue refuses more and keeps
 * the old value). MAX: its 150.0 in the ServerOptions constructor becomes 200.0 (CarController's engine force is
 * power x ... x (1 - km/h / 200), so no car pulls past 200 anyway), on servers and games with the
 * add-on (the admin window's Change Server Option reads the client's own copy). A server sends every public option to
 * a client as name + text when it joins (ConnectionDetails.writeServerOptions) and after /reloadoptions
 * (ReloadOptionsPacket.write), and the client puts each through ServerOptions.putOption = parse; a game without the
 * add-on would refuse 400 and keep 70. So SEND_JOIN / SEND_RELOAD (server): while SpeedLimit is above 150 the
 * vanilla entry says 150 and an extra entry "ZomboidFixesB42.SpeedLimit" behind it carries the real value; a game
 * without the add-on finds no such option (getOptionByName null) and drives as at 150; RECEIVE (client, putOption)
 * applies the extra entry after the vanilla one. A server without the add-on sends at most 150. At 200 the cap and the
 * engine cut-off sit where the engine stops pulling, and the speed anti-cheat (tiles a second against the SpeedLimit
 * number) never fires.
 */
public final class VehicleSpeedLimit {
   private static final ClassDesc VEHICLE = ClassDesc.ofInternalName("zombie/vehicles/BaseVehicle");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/VehicleSpeed");

   public static final Patch PATCH = new Patch(
      "VehicleSpeedLimit",
      "zombie/vehicles/BaseVehicle",
      "updateVelocityMultiplier", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization b42.23.0-20261218-1530-4ac50dc2's BaseVehicle
      // (same code, the early return compiled as a jump to the tail)
      Set.of("bf2a3373a08b4d8f", "9f1082b8967ac361"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ConstantInstruction c && c.constantValue() instanceof Float f && f == 34.0F) {
               b.aload(0).getfield(VEHICLE, "breakingSlowFactor", ConstantDescs.CD_float)
                  .invokestatic(RUNTIME, "cap", MethodTypeDesc.of(ConstantDescs.CD_float, ConstantDescs.CD_float));
               return;
            }
            b.with(e);
         }
      });

   private static final ClassDesc OPTIONS = ClassDesc.ofInternalName("zombie/network/ServerOptions");
   private static final ClassDesc OPTION_RT = ClassDesc.ofInternalName("zfix/rt/SpeedLimitOption");
   private static final ClassDesc LIST = ClassDesc.ofInternalName("java/util/ArrayList");

   public static final Patch MAX = new Patch(
      "VehicleSpeedLimit",
      "zombie/network/ServerOptions",
      "<init>", "()V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace ServerOptions
      Set.of("499e29721a608cf3", "bde5234dafaef84b"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            // the only double 150.0 in the constructor is SpeedLimit's maximum
            if (e instanceof ConstantInstruction c && c.constantValue() instanceof Double d && d == 150.0) {
               b.loadConstant(200.0);
               return;
            }
            b.with(e);
         }
      });

   /** getPublicOptions / getOption in a server's option writer -> SpeedLimitOption's versions. */
   private static CodeTransform sendTransform() {
      return new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asSymbol().equals(OPTIONS)) {
               if (i.name().equalsString("getPublicOptions")) {
                  b.invokestatic(OPTION_RT, "publicOptions", MethodTypeDesc.of(LIST, OPTIONS));
                  return;
               }
               if (i.name().equalsString("getOption") && i.typeSymbol().parameterCount() == 1) {
                  b.invokestatic(OPTION_RT, "value", MethodTypeDesc.of(ConstantDescs.CD_String, OPTIONS, ConstantDescs.CD_String));
                  return;
               }
            }
            b.with(e);
         }
      };
   }

   public static final Patch SEND_JOIN = new Patch(
      "VehicleSpeedLimit",
      "zombie/network/ConnectionDetails",
      "writeServerOptions", "(Lzombie/core/network/ByteBufferWriter;)V",
      Set.of("3e87d9fc1edf3e83"),
      sendTransform());

   public static final Patch SEND_RELOAD = new Patch(
      "VehicleSpeedLimit",
      "zombie/network/packets/ReloadOptionsPacket",
      "write", "(Lzombie/core/network/ByteBufferWriter;)V",
      Set.of("b3cf8fd6185d680a"),
      sendTransform());

   public static final Patch RECEIVE = new Patch(
      "VehicleSpeedLimit",
      "zombie/network/ServerOptions",
      "putOption", "(Ljava/lang/String;Ljava/lang/String;)V",
      Set.of("a88bb23408fc9c2f"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            Label vanilla = b.newLabel();
            b.aload(1).aload(2).invokestatic(OPTION_RT, "put", MethodTypeDesc.of(ConstantDescs.CD_boolean, ConstantDescs.CD_String, ConstantDescs.CD_String))
               .ifeq(vanilla).return_().labelBinding(vanilla);
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   private VehicleSpeedLimit() {
   }
}
