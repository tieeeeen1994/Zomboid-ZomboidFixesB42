package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.FieldInstruction;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * An animal pen's catch-up after it was out of range (42.22.2, traced 2026-11-10 / 2026-11-29). Four patches, one
 * java.ini line (AnimalPenCatchUp):
 *
 * BABIES: DesignationZoneAnimal.doMeta makes up the away hours of every baby once per animal in the pen, its baby loop
 * being `for (i = 0; i < isoAnimals.size(); i++) for (animal : isoAnimals) if (baby) updateStatsAway(hours)`: in a pen of
 * 20 each chick, calf or lamb ages, eats and grows 20 times over. The loop's isoAnimals.size() (the method's only
 * Set.size call) becomes 1, so each baby is made up once, like every adult. The Lua fix BabyAnimalCatchUp keeps the
 * babies out of vanilla's pass instead.
 *
 * FROZEN: AnimalManagerMain.fromWorker sets fromMeta = true on an animal the animal worker puts back into a pen (not
 * while loading), IsoAnimal.updateInternal does nothing while it is set, and only updateStatsAway (the pen's doMeta)
 * clears it. An animal that arrives after its pen's doMeta already ran stays frozen, and invisible to every client,
 * until the pen goes away and comes back. Here fromMeta is set only while the pen's catch-up is still to come (its
 * zone not marked streamed yet); an animal arriving later lives on at once, without making up the hours it was away.
 *
 * OVERLAP, HUTCH: each zone's doMeta starts with its own check(), which takes every animal and hutch on its squares,
 * so one where zones overlap (pens drawn as several overlapping zones) was made up once per zone: aged, fed, grown
 * and dirtied N times over. IsoAnimal.updateStatsAway(hours) and IsoHutch.doMeta(hours) now pay only the hours after
 * the last catch-up that object got (zfix.rt.AnimalArrival.hoursToPay): a repeat is 0 hours, which still clears
 * fromMeta. This also covers the baby loop's repeats.
 *
 * SAVE, RESTART: a pen's away time was lost at every restart or reload. DesignationZone.streamed is not saved and starts
 * true, so the first checkStreamed after a load writes the current hour over the saved hourLastSeen of a pen that is
 * out of range: a farm left for months on a server that restarts daily was made up for the hours since the last
 * restart only (no eggs, dung, growth, hunger). DesignationZone.save now writes the current hour for a pen that is live
 * and records each saved value in <save>/zomboidfixes_pens.txt; the first check after a load keeps a saved hour that
 * file confirms (zfix.rt.PenAway). The Lua fix PenAwayAfterRestart pays the lost hours afterwards instead.
 *
 * Server and single player (a client's doMeta is AnimalPenClientReplay's). A client without the Java add-on gets the
 * same packets, only about the right animals.
 */
public final class AnimalPenCatchUp {
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/AnimalArrival");
   private static final ClassDesc ANIMAL = ClassDesc.ofInternalName("zombie/characters/animals/IsoAnimal");

   public static final Patch BABIES = new Patch(
      "AnimalPenCatchUp",
      "zombie/iso/areas/DesignationZoneAnimal",
      "doMeta", "(I)V",
      // 42.22.2 (3d39148846), the game's code
      Set.of("67d262b65742e4f7", "fixed:b0eb123e64b9b6a1"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof InvokeInstruction i && i.owner().asInternalName().equals("java/util/Set") && i.name().equalsString("size")) {
               b.pop().iconst_1(); // the baby loop's bound: one pass
               return;
            }
            b.with(e);
         }
      });

   public static final Patch FROZEN = new Patch(
      "AnimalPenCatchUp",
      "zombie/characters/animals/AnimalManagerMain",
      "fromWorker", "(Ljava/util/ArrayList;)V",
      // 42.22.2 (3d39148846), the game's code
      Set.of("588f389a35b0013b"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.PUTFIELD
               && f.owner().asSymbol().equals(ANIMAL) && f.name().equalsString("fromMeta")) {
               b.invokestatic(RUNTIME, "setFromMeta", MethodTypeDesc.of(ConstantDescs.CD_void, ANIMAL, ConstantDescs.CD_boolean));
               return;
            }
            b.with(e);
         }
      });

   public static final Patch OVERLAP = hoursPatch("zombie/characters/animals/IsoAnimal", "updateStatsAway", "36698e8e94a57d31", "68f56f830ab10339", "7257aa8421122acf",
      // PZ Optimization b42.23.0-20261215-1158-a2c716a1's IsoAnimal (same code, isWild's early return compiled as a jump to the tail)
      "37f8982212f39a5e");
   public static final Patch HUTCH = hoursPatch("zombie/iso/objects/IsoHutch", "doMeta", "d2fdb444f8d8c55f");

   /** At the start of an (I)V catch-up method: hours = AnimalArrival.hoursToPay(this, hours). */
   private static Patch hoursPatch(String owner, String method, String... fingerprints) {
      return new Patch(
         "AnimalPenCatchUp",
         owner,
         method, "(I)V",
         // 42.22.2 (3d39148846), the game's code (IsoAnimal also PZ Optimization's own copy, clients)
         Set.of(fingerprints),
         new CodeTransform() {
            @Override
            public void atStart(CodeBuilder b) {
               b.aload(0).iload(1)
                  .invokestatic(RUNTIME, "hoursToPay", MethodTypeDesc.of(ConstantDescs.CD_int, ConstantDescs.CD_Object, ConstantDescs.CD_int))
                  .istore(1);
            }

            @Override
            public void accept(CodeBuilder b, CodeElement e) {
               b.with(e);
            }
         });
   }

   private static final ClassDesc ZONE = ClassDesc.ofInternalName("zombie/iso/areas/DesignationZone");
   private static final ClassDesc PEN_AWAY = ClassDesc.ofInternalName("zfix/rt/PenAway");

   public static final Patch SAVE = new Patch(
      "AnimalPenCatchUp",
      "zombie/iso/areas/DesignationZone",
      "save", "(Ljava/nio/ByteBuffer;)V",
      // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace DesignationZone
      Set.of("9f5515dbca0db6f9"),
      new CodeTransform() {
         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof FieldInstruction f && f.opcode() == Opcode.GETFIELD && f.name().equalsString("hourLastSeen")) {
               // stack: this -> the hour to save
               b.invokestatic(PEN_AWAY, "savedHour", MethodTypeDesc.of(ConstantDescs.CD_int, ZONE));
               return;
            }
            b.with(e);
         }
      });

   public static final Patch RESTART = new Patch(
      "AnimalPenCatchUp",
      "zombie/iso/areas/DesignationZone",
      "checkStreamed", "()V",
      Set.of("57944e5cc1dbcf08"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            java.lang.classfile.Label game = b.newLabel();
            b.aload(0).invokestatic(PEN_AWAY, "firstCheck", MethodTypeDesc.of(ConstantDescs.CD_boolean, ZONE))
               .ifeq(game).return_().labelBinding(game);
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   private AnimalPenCatchUp() {
   }
}
