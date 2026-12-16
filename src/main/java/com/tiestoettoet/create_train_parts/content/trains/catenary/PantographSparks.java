package com.tiestoettoet.create_train_parts.content.trains.catenary;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.Vec3;

/** Client only: electric sparks tinted blue. */
public class PantographSparks {

	public static void spawn(Vec3 pos, Vec3 motion) {
		Particle particle = Minecraft.getInstance().particleEngine
			.createParticle(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, motion.x, motion.y, motion.z);
		if (particle == null)
			return;
		float shade = Minecraft.getInstance().level.random.nextFloat() * .25f;
		particle.setColor(.35f + shade, .65f + shade, 1);
	}

}
