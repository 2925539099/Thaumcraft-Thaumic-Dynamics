package com.mysterydynamics.item;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * 矩阵枢纽的物品形态。
 *
 * <p>物品渲染器由 {@code RegisterClientExtensionsEvent} 注册（见
 * {@code com.mysterydynamics.client.ClientEvents#registerClientExtensions}），
 * 不再覆写已废弃的 {@code Item#initializeClient}。</p>
 */
public class MatrixHubItem extends BlockItem {

    public MatrixHubItem(Block block, Item.Properties properties) {
        super(block, properties);
    }
}
