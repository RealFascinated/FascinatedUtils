package cc.fascinated.fascinatedutils.mixin.rendersubmit.particleengine;

import cc.fascinated.fascinatedutils.mixininterface.render.ParticleEngineAccess;
import cc.fascinated.fascinatedutils.systems.turboparticles.ParticleEngineHooks;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.ParticleResources;
import net.minecraft.client.particle.TrackingEmitter;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.ParticlesRenderState;
import net.minecraft.core.particles.ParticleLimit;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

@Mixin(ParticleEngine.class)
public class ParticleEngineMixin implements ParticleEngineAccess {
    @Unique
    private static final ParticleEngineHooks ALUMITE$HOOKS = new ParticleEngineHooks();

    @Shadow
    @Final
    @Mutable
    private Queue<TrackingEmitter> trackingEmitters;

    @Shadow
    @Final
    @Mutable
    private Queue<Particle> particlesToAdd;

    @Shadow
    @Final
    private Map<ParticleRenderType, ParticleGroup<?>> particles;

    @Shadow
    @Final
    @Mutable
    private RandomSource random;

    @Override
    public Map<ParticleRenderType, ParticleGroup<?>> getParticles() {
        return particles;
    }

    @Inject(method = "createParticle", at = @At("HEAD"), cancellable = true)
    private void alumite$onCreateParticle(ParticleOptions options, double x, double y, double z, double vx, double vy, double vz, CallbackInfoReturnable<Particle> cir) {
        if (ALUMITE$HOOKS.blocksParticle(options)) {
            cir.setReturnValue(null);
        }
    }

    // The async tick drains these queues while the main thread keeps adding to them, and the tick and the render
    // thread both draw from the random source, which LegacyRandomSource does not allow across threads.
    @Inject(method = "<init>", at = @At("TAIL"))
    private void alumite$useConcurrentQueuesAndThreadSafeRandom(ClientLevel level, ParticleResources resourceManager, CallbackInfo ci) {
        trackingEmitters = new ConcurrentLinkedQueue<>();
        particlesToAdd = new ConcurrentLinkedQueue<>();
        random = RandomSource.createThreadSafe();
    }

    @WrapMethod(method = "tick")
    private void alumite$tickAsync(Operation<Void> original) {
        ALUMITE$HOOKS.tick(original);
    }

    // The particle limit counters are touched by the tick worker and by main-thread spawns.
    @WrapMethod(method = "add")
    private void alumite$addSynchronized(Particle particle, Operation<Void> original) {
        synchronized (this) {
            original.call(particle);
        }
    }

    @WrapMethod(method = "updateCount")
    private void alumite$updateCountSynchronized(ParticleLimit limit, int change, Operation<Void> original) {
        synchronized (this) {
            original.call(limit, change);
        }
    }

    @Inject(method = {"setLevel", "clearParticles"}, at = @At("HEAD"))
    private void alumite$awaitTickBeforeStateAccess(CallbackInfo ci) {
        ALUMITE$HOOKS.awaitTick();
    }

    @Inject(method = "countParticles", at = @At("HEAD"))
    private void alumite$awaitTickBeforeCount(CallbackInfoReturnable<String> cir) {
        ALUMITE$HOOKS.awaitTick();
    }

    @Inject(method = "extract", at = @At("HEAD"))
    private void alumite$onExtractHead(ParticlesRenderState particlesRenderState, Frustum frustum, Camera camera, float partialTickTime, CallbackInfo ci) {
        ALUMITE$HOOKS.extract(camera, frustum, particles);
    }
}
