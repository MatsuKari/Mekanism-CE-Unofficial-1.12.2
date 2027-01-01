package mekanism.common.multiblock;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.text.ITextComponent;

import javax.annotation.Nullable;

/**
 * Implemented by the tiles of structures that can explain why the structure does not form.
 */
public interface IStructurePart {

    /**
     * Whether this block is currently used by a formed structure.
     */
    boolean isPartOfFormedStructure();

    /**
     * Whether this tile validates the structure, and so is able to explain what is wrong with it.
     */
    default boolean canDescribeStructure() {
        return false;
    }

    /**
     * Tries to form the structure and explains the first thing that is wrong with it if that did not work.
     *
     * @return null if the structure formed or if there is nothing to explain
     */
    @Nullable
    default ITextComponent describeStructureProblem() {
        return null;
    }

    /**
     * Whether a structure with this block never forms without a controller.
     */
    default boolean needsController() {
        return false;
    }

    /**
     * Whether this block is glass that every multiblock without a reactor in its name accepts in its walls, like the reactor glass of Mekanism 10.
     */
    default boolean isUniversalGlass() {
        return false;
    }

    /**
     * Whether the tile next to this block may belong to the same structure.
     */
    default boolean connectsTo(TileEntity neighbor) {
        return false;
    }
}
