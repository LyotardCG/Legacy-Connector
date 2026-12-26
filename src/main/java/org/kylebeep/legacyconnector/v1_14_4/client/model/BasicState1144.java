package org.kylebeep.legacyconnector.v1_14_4.client.model;

/** Forge 28's {@code BasicState}: a Forge model state as Minecraft's, with its UV lock. */
public class BasicState1144 implements HostState1144 {
    private final IModelState1144 state;
    private final boolean uvLock;

    public BasicState1144(IModelState1144 state, boolean uvLock) {
        this.state = state;
        this.uvLock = uvLock;
    }

    @Override
    public IModelState1144 getState() {
        return state;
    }

    @Override
    public boolean isUvLocked() {
        return uvLock;
    }
}
