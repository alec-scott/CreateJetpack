package com.possible_triangle.create_jetpack

import com.possible_triangle.create_jetpack.compat.TrinketsCompat
import com.possible_triangle.create_jetpack.config.Configs
import net.fabricmc.loader.api.FabricLoader
import com.possible_triangle.create_jetpack.index.CJBlockEntities
import com.possible_triangle.create_jetpack.index.CJBlocks
import com.possible_triangle.create_jetpack.index.CJItems
import com.possible_triangle.create_jetpack.index.CJRecipeTypes
import com.possible_triangle.create_jetpack.world.item.JetpackItem
import net.fabricmc.fabric.api.item.v1.EnchantmentEvents
import net.fabricmc.fabric.api.util.TriState
import com.possible_triangle.flightlib.api.IFlightApi
import com.zurrtum.create.infrastructure.particle.AirParticleData
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.DamageTypeTags

// 26.1 Fabric port: Create Fly has no Registrate, so content is registered directly (see PORTING-26.1.md).
object CJContent {
    @JvmStatic
    fun register() {
        CJBlocks.register()
        CJItems.register()
        CJBlockEntities.register()
        if (FabricLoader.getInstance().isModLoaded("trinkets")) TrinketsCompat.register()
        CJRecipeTypes.register()

        // Upstream (NeoForge) filtered enchantments through IItemExtension.supportsEnchantment
        EnchantmentEvents.ALLOW_ENCHANTING.register { enchantment, target, _ ->
            if (target.item is JetpackItem && !Configs.SERVER.enchantments.isAllowed(enchantment)) {
                TriState.FALSE
            } else {
                TriState.DEFAULT
            }
        }

        // 26.1 port addition (not upstream, requested by the server owner): with the engine on and air left, the
        // jetpack fires a blast just before landing that cancels fall damage, costing one second of climbing air.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register { entity, source, _ ->
            if (!Configs.landingBlast || !source.`is`(DamageTypeTags.IS_FALL)) return@register true
            val context = IFlightApi.INSTANCE.findActiveJetpack(entity) ?: return@register true
            val jetpack = context.jetpack as? JetpackItem ?: return@register true
            if (!jetpack.consumeLandingBlast(context)) return@register true
            (entity.level() as? ServerLevel)?.sendParticles(
                AirParticleData(1F, 0.05F), entity.x, entity.y + 0.1, entity.z, 16, 0.4, 0.05, 0.4, 0.1,
            )
            false
        }
    }
}
