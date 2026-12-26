package com.felgyle.ir.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Prevents the singleplayer world-exit infinite "Saving world" deadlock:
 * When the client disconnects, VoiceChat / client teardown can take ~500 ms inside {@code connection.close()},
 * giving the integrated server thread time to see the local player log out and exit its tick loop into
 * {@code stopServer()}. When the Render thread then calls {@code IntegratedServer.halt(false)}, vanilla calls
 * {@code executeBlocking(lambda)} -> {@code submitAsync(...).join()}, which blocks the Render thread forever
 * because the server thread will never drain {@code pendingRunnables} again.
 */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerHaltMixin {
	@WrapOperation(
		method = "halt",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/client/server/IntegratedServer;executeBlocking(Ljava/lang/Runnable;)V"
		)
	)
	private void ir$guardHaltExecuteBlocking(
		final IntegratedServer instance,
		final Runnable task,
		final Operation<Void> original
	) {
		if (!instance.isRunning() || instance.isStopped() || instance.isShutdown()) {
			return;
		}
		if (instance.isSameThread()) {
			task.run();
			return;
		}
		CompletableFuture<Void> future = instance.submit(task);
		long deadlineNanos = System.nanoTime() + 1_500_000_000L;
		while (!future.isDone()) {
			if (!instance.isRunning() || instance.isStopped() || instance.isShutdown() || System.nanoTime() > deadlineNanos) {
				future.cancel(false);
				return;
			}
			try {
				Thread.sleep(5L);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				return;
			}
		}
	}
}
