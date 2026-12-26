package org.kylebeep.legacyconnector.v1_17_1.migrate;

/**
 * 1.17's {@code ProtoTickList}: the ticks a chunk collects while it is generated. A type of its own beside {@link TickList1171}, because a mod's chunk class
 * that overrides {@code getBlockTicks} has one method for each of the two return types. Made by {@link Ticks1171#protoBlockTicks}.
 */
public interface ProtoTickList1171<T> extends TickList1171<T> {}
