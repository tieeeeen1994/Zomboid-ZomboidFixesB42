package zfix.patches;

import java.lang.classfile.CodeBuilder;
import java.lang.classfile.CodeElement;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.Label;
import java.lang.classfile.TypeKind;
import java.lang.classfile.instruction.ReturnInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.util.Set;
import zfix.Patch;

/**
 * What the server puts into or takes out of a bag in a car or in furniture reaches the players (42.22.2, traced
 * 2026-10-19 / 2026-11-29); see zfix.rt.BagSends. Six patches, one java.ini line (BagContentsSync): each of GameServer's
 * five container sends is wrapped in BagSends.enter / exit (exit before every return and in a catch-all handler), and
 * ServerMap.preupdate (once per server update) flushes the queued whole-bag resends. Server only; the packets are
 * vanilla's.
 */
public final class BagContentsSync {
   private static final ClassDesc CONTAINER = ClassDesc.ofInternalName("zombie/inventory/ItemContainer");
   private static final ClassDesc RUNTIME = ClassDesc.ofInternalName("zfix/rt/BagSends");
   private static final MethodTypeDesc ENTER = MethodTypeDesc.of(ConstantDescs.CD_Object, CONTAINER);
   private static final MethodTypeDesc EXIT = MethodTypeDesc.of(ConstantDescs.CD_void, CONTAINER, ConstantDescs.CD_Object);

   /** enter(arg 0) at the start, exit(arg 0, token) before each return and when the body throws. */
   private static CodeTransform wrapped() {
      return CodeTransform.ofStateful(() -> new CodeTransform() {
         private int token;
         private Label start;

         @Override
         public void atStart(CodeBuilder b) {
            token = b.allocateLocal(TypeKind.REFERENCE);
            b.aload(0).invokestatic(RUNTIME, "enter", ENTER).astore(token);
            start = b.newBoundLabel();
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            if (e instanceof ReturnInstruction) {
               b.aload(0).aload(token).invokestatic(RUNTIME, "exit", EXIT);
            }
            b.with(e);
         }

         @Override
         public void atEnd(CodeBuilder b) {
            Label end = b.newBoundLabel();
            Label handler = b.newBoundLabel();
            b.aload(0).aload(token).invokestatic(RUNTIME, "exit", EXIT).athrow();
            b.exceptionCatchAll(start, end, handler);
         }
      });
   }

   private static Patch send(String method, String desc, String fingerprint) {
      return new Patch("BagContentsSync", "zombie/network/GameServer", method, desc, Set.of(fingerprint), wrapped());
   }

   // 42.22.2 (3d39148846), the game's code; PZ Optimization does not replace GameServer or ServerMap
   public static final Patch ADD = send("sendAddItemToContainer", "(Lzombie/inventory/ItemContainer;Lzombie/inventory/InventoryItem;)V", "b8aa04e1aa6b486b");
   public static final Patch ADD_ALL = send("sendAddItemsToContainer", "(Lzombie/inventory/ItemContainer;Ljava/util/ArrayList;)V", "b8aa04e1aa6b486b");
   public static final Patch REPLACE = send("sendReplaceItemInContainer",
      "(Lzombie/inventory/ItemContainer;Lzombie/inventory/InventoryItem;Lzombie/inventory/InventoryItem;)V", "557a26103d978a74");
   public static final Patch REMOVE = send("sendRemoveItemFromContainer", "(Lzombie/inventory/ItemContainer;Lzombie/inventory/InventoryItem;)V", "8336857ee0565ba2");
   public static final Patch REMOVE_ALL = send("sendRemoveItemsFromContainer", "(Lzombie/inventory/ItemContainer;Ljava/util/ArrayList;)V", "8336857ee0565ba2");

   public static final Patch FLUSH = new Patch(
      "BagContentsSync",
      "zombie/network/ServerMap",
      "preupdate", "()V",
      // e191639c: PZ Optimization b42.23.0-20261218-1530-4ac50dc2's ServerMap (adds a cell sort branch; the edit only
      // calls flush at the start)
      Set.of("c5e3405a46b9b0ec", "e8665bcd59cf33fa", "e191639cd6786fc1"),
      new CodeTransform() {
         @Override
         public void atStart(CodeBuilder b) {
            b.invokestatic(RUNTIME, "flush", MethodTypeDesc.of(ConstantDescs.CD_void));
         }

         @Override
         public void accept(CodeBuilder b, CodeElement e) {
            b.with(e);
         }
      });

   private BagContentsSync() {
   }
}
