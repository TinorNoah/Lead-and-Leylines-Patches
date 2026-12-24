package dev.leadandleylines.patches;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.api.source.ISourceTile;

/** Presents a capability-only source container to Ars Nouveau. Adapted from CraftoriaCore (MIT), see THIRD_PARTY_NOTICES.md. */
public record SourceCapTile(ISourceCap cap) implements ISourceTile {
    @Override
    public int getTransferRate() {
        return cap.getMaxExtract();
    }

    @Override
    public boolean canAcceptSource() {
        return cap.canReceive();
    }

    @Override
    public boolean canProvideSource() {
        return cap.canExtract();
    }

    @Override
    public int getSource() {
        return cap.getSource();
    }

    @Override
    public int getMaxSource() {
        // ME Source Jars report the free space of the network as their capacity.
        return (int) Math.min((long) getSource() + cap.receiveSource(Integer.MAX_VALUE, true), Integer.MAX_VALUE);
    }

    @Override
    public int setSource(int source) {
        int change = source - getSource();
        if (change > 0) cap.receiveSource(change, false);
        else if (change < 0) cap.extractSource(-change, false);
        return getSource();
    }

    // The one-argument forms return the new total, the simulating forms the amount moved.
    @Override
    public int addSource(int source) {
        cap.receiveSource(source, false);
        return getSource();
    }

    @Override
    public int addSource(int source, boolean simulate) {
        return cap.receiveSource(source, simulate);
    }

    @Override
    public int removeSource(int source) {
        cap.extractSource(source, false);
        return getSource();
    }

    @Override
    public int removeSource(int source, boolean simulate) {
        return cap.extractSource(source, simulate);
    }
}
