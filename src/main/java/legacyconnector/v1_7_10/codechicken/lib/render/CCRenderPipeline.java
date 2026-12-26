package legacyconnector.v1_7_10.codechicken.lib.render;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeMap;

/**
 * The operations run for each vertex: the requested ones that say (load) they apply to the model, and the model's own data (attributes) they need. They run in
 * the order of their ids, each after the operations it depends on; of two with the same id the later one counts, as in the library.
 */
public class CCRenderPipeline {
    private static final class Node {
        CCRenderState.IVertexOperation op;
        final Set<Integer> after = new LinkedHashSet<>();
    }

    /** Collects operations in the order of calls; {@link #render()} runs them. */
    public class PipelineBuilder {
        public PipelineBuilder add(CCRenderState.IVertexOperation op) {
            requested.add(op);
            return this;
        }

        public PipelineBuilder add(CCRenderState.IVertexOperation... ops) {
            requested.addAll(List.of(ops));
            return this;
        }

        public void build() {
            rebuild();
        }

        public void render() {
            rebuild();
            CCRenderState.render();
        }
    }

    private final PipelineBuilder builder = new PipelineBuilder();
    private final List<CCRenderState.IVertexOperation> requested = new ArrayList<>();
    /** Attributes of the model the last build switched on. */
    private final List<CCRenderState.VertexAttribute<?>> attributes = new ArrayList<>();
    private final List<CCRenderState.IVertexOperation> running = new ArrayList<>();
    /** By operation id, while building. */
    private final TreeMap<Integer, Node> nodes = new TreeMap<>();
    private Node loading;

    public void reset() {
        requested.clear();
        unbuild();
    }

    private void unbuild() {
        for (CCRenderState.VertexAttribute<?> a : attributes) a.active = false;
        attributes.clear();
        running.clear();
        nodes.clear();
    }

    /** Starts a new list of operations for the current model. */
    public PipelineBuilder builder() {
        requested.clear();
        return builder;
    }

    public void setPipeline(CCRenderState.IVertexOperation... ops) {
        requested.clear();
        requested.addAll(List.of(ops));
        rebuild();
    }

    /** The operation being loaded runs after the one with this id, if that one runs at all. */
    public void addRequirement(int operationID) {
        if (loading != null) loading.after.add(operationID);
    }

    /** The operation being loaded needs the attribute, which is switched on and runs first. */
    public void addDependency(CCRenderState.VertexAttribute<?> attribute) {
        addRequirement(attribute.operationID());
        addAttribute(attribute);
    }

    public void addAttribute(CCRenderState.VertexAttribute<?> attribute) {
        if (attribute.active) return;
        attribute.active = true;
        attributes.add(attribute);
    }

    /** Resolves the requested operations against the current model; without any, vertices are drawn as they are. */
    public void rebuild() {
        unbuild();
        if (requested.isEmpty() || CCRenderState.model == null) return;
        if (CCRenderState.useNormals) addAttribute(CCRenderState.normalAttrib);
        if (CCRenderState.useColour) addAttribute(CCRenderState.colourAttrib);
        if (CCRenderState.computeLighting) addAttribute(CCRenderState.lightingAttrib);
        for (CCRenderState.IVertexOperation op : requested) load(op);
        // loading an attribute may switch on others, which join the end of the list
        for (int i = 0; i < attributes.size(); i++) {
            CCRenderState.VertexAttribute<?> a = attributes.get(i);
            if (!load(a)) a.active = false;
        }
        loading = null;
        for (Integer id : new ArrayList<>(nodes.keySet())) run(id);
        nodes.clear();
    }

    private boolean load(CCRenderState.IVertexOperation op) {
        loading = nodes.computeIfAbsent(op.operationID(), id -> new Node());
        boolean applies = op.load();
        if (applies) loading.op = op;
        return applies;
    }

    private void run(Integer id) {
        Node node = nodes.remove(id); // removed first: a circle of dependencies ends here
        if (node == null || node.op == null) return;
        for (Integer before : node.after) run(before);
        running.add(node.op);
    }

    public void operate() {
        for (int i = 0; i < running.size(); i++) running.get(i).operate();
    }

    public void render() {
        CCRenderState.render();
    }
}
