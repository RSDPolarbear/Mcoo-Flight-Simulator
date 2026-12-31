package dev.betterelytra.gui;

import dev.hiore.components.ComponentContext;
import dev.hiore.components.ComponentTree;
import dev.hiore.components.OreWidget;
import dev.hiore.components.platform.IInputEvent;
import dev.hiore.components.platform.IRenderContext;
import dev.hiore.components.platform.InputEvent;
import dev.hiore.components.scene.SceneInstance;
import dev.hiore.components.scene.SceneModel;
import dev.hiore.core.geom.Rect2f;
import dev.hiore.theme.SizeToken;

/**
 * Hosts the complete simple-panel component tree at 75% of its original displayed size.
 *
 * <p>The outer scene keeps the original 512x288 canvas and CONTAIN fit, so the unscaled UI would
 * still fill the window. This widget owns a second, independent HiOre tree and renders it with a
 * 0.75 transform centred in that canvas. Everything inside the tree - type, controls, cards,
 * tooltips, dropdowns and overlays - scales together. The inner PANEL root paints its dark
 * backdrop only inside the scaled menu bounds; the surrounding window stays transparent so the
 * game is visible outside the panel. Pointer and keyboard input are translated into the inner
 * tree's coordinate space so the visible controls remain interactive.</p>
 *
 * <p>Only HiOre public API is used: {@link SceneModel#instantiate}, {@link ComponentTree},
 * {@link OreWidget}, {@link IRenderContext#pushTransform} and the public input types.</p>
 */
final class ScaledPanelView extends OreWidget {
    static final float SCALE = 0.75f;
    static final int SCENE_WIDTH = SizeToken.HUB_WIDTH.value();
    static final int SCENE_HEIGHT = SizeToken.HUB_HEIGHT.value();
    private static final Rect2f INNER_VIEWPORT = new Rect2f(0f, 0f, SCENE_WIDTH, SCENE_HEIGHT);
    private static final float OUTSIDE = -100000f;

    private final SceneInstance inner;
    private float pointerX = SCENE_WIDTH * 0.5f;
    private float pointerY = SCENE_HEIGHT * 0.5f;

    ScaledPanelView(ComponentContext context, SceneModel innerScene, Holder holder) {
        super(context);
        style().width(SCENE_WIDTH).height(SCENE_HEIGHT).flexShrink(0f);
        this.inner = innerScene.instantiate(context);
        // Match HiOreHost's initial focus policy: the embedded tree yields keyboard focus until
        // a control is clicked (or tabbed into).
        this.inner.tree().clearFocus();
        this.inner.layout(INNER_VIEWPORT);
        holder.view = this;
    }

    ComponentTree tree() {
        return inner.tree();
    }

    ComponentContext context() {
        return context;
    }

    private float visualLeft() {
        return bounds().x() + (bounds().width() - SCENE_WIDTH * SCALE) * 0.5f;
    }

    private float visualTop() {
        return bounds().y() + (bounds().height() - SCENE_HEIGHT * SCALE) * 0.5f;
    }

    private float toInnerX(float x) {
        return (x - visualLeft()) / SCALE;
    }

    private float toInnerY(float y) {
        return (y - visualTop()) / SCALE;
    }

    @Override
    public boolean contains(float x, float y) {
        if (isQuarantined() || bounds().isEmpty()) {
            return false;
        }
        float left = visualLeft();
        float top = visualTop();
        return x >= left && x < left + SCENE_WIDTH * SCALE
                && y >= top && y < top + SCENE_HEIGHT * SCALE;
    }

    @Override
    public OreWidget hitTest(float x, float y) {
        return contains(x, y) ? this : null;
    }

    /**
     * The outer host owns the scene tick. Drive the embedded tree with the same order as
     * {@code SceneTickDriver}: update widgets first, then resolve layout.
     */
    @Override
    public void update(float deltaSeconds) {
        if (isQuarantined()) {
            return;
        }
        inner.update(deltaSeconds);
        inner.layout(INNER_VIEWPORT);
    }

    @Override
    public void renderBackground(IRenderContext ctx) {
        if (isQuarantined()) {
            return;
        }
        ctx.pushTransform(visualLeft(), visualTop(), SCALE);
        try {
            inner.tree().renderBackground(ctx);
        } finally {
            ctx.popTransform();
        }
    }

    @Override
    public void renderForeground(IRenderContext ctx) {
        if (isQuarantined()) {
            return;
        }
        ctx.pushTransform(visualLeft(), visualTop(), SCALE);
        try {
            inner.tree().renderForeground(ctx);
        } finally {
            ctx.popTransform();
        }
    }

    @Override
    public boolean pointerDown(float x, float y) {
        if (!contains(x, y)) {
            return false;
        }
        rememberPointer(x, y);
        inner.tree().dispatch(new InputEvent(IInputEvent.Kind.POINTER_DOWN,
                pointerX, pointerY, 0, 0, 0));
        // Always capture through the outer tree so drags that leave the scaled rectangle still
        // reach the embedded tree's own captured control (sliders, scrollbars, key binds, ...).
        return true;
    }

    @Override
    public boolean pointerMove(float x, float y) {
        rememberPointer(x, y);
        return inner.tree().dispatch(new InputEvent(IInputEvent.Kind.POINTER_MOVE,
                pointerX, pointerY, 0, 0, 0));
    }

    @Override
    public boolean pointerUp(float x, float y) {
        rememberPointer(x, y);
        inner.tree().dispatch(new InputEvent(IInputEvent.Kind.POINTER_UP,
                pointerX, pointerY, 0, 0, 0));
        return true;
    }

    @Override
    public boolean wheel(int delta) {
        return inner.tree().dispatch(new InputEvent(IInputEvent.Kind.WHEEL,
                pointerX, pointerY, delta, 0, 0));
    }

    @Override
    public void setHovered(boolean hovered) {
        super.setHovered(hovered);
        if (!hovered) {
            // The outer tree told us the pointer left the scaled rectangle. Park the embedded
            // tree's hover state far outside its viewport so no control stays highlighted.
            inner.tree().dispatch(new InputEvent(IInputEvent.Kind.POINTER_MOVE,
                    OUTSIDE, OUTSIDE, 0, 0, 0));
        }
    }

    private void rememberPointer(float x, float y) {
        pointerX = toInnerX(x);
        pointerY = toInnerY(y);
    }

    /** Shared between the outer scene factory and the screen that owns the latest remount. */
    static final class Holder {
        private ScaledPanelView view;

        ScaledPanelView get() {
            return view;
        }
    }
}
