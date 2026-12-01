package com.arcanespirits.item;

import com.arcanespirits.magic.Element;
import net.minecraft.world.item.Item;

public class EssenceItem extends Item {
    private final Element element;

    public EssenceItem(Element element, Properties properties) {
        super(properties);
        this.element = element;
    }

    public Element element() { return element; }
}
