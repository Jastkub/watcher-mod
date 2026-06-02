package pl.jastk.watcher.world;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import pl.jastk.watcher.entity.WatcherEntity;
import pl.jastk.watcher.entity.WatcherQueries;

public final class AnimalPanicSystem {
    private static final double INFLUENCE_RADIUS = 52.0D;

    private AnimalPanicSystem() {
    }

    public static void tick(ServerLevel level) {
        if (level.getGameTime() % 10 != 0) {
            return;
        }

        WatcherEntity watcher = WatcherQueries.getRealWatcher(level);
        if (watcher == null) {
            return;
        }

        AABB box = watcher.getBoundingBox().inflate(INFLUENCE_RADIUS, 24.0D, INFLUENCE_RADIUS);
        List<Animal> animals = level.getEntitiesOfClass(Animal.class, box, Animal::isAlive);
        Vec3 watcherPos = watcher.position();

        for (Animal animal : animals) {
            double distance = animal.distanceTo(watcher);
            if (distance > INFLUENCE_RADIUS) {
                continue;
            }

            animal.getLookControl().setLookAt(watcher, 40.0F, 40.0F);

            Vec3 flee = animal.position().subtract(watcherPos).normalize().scale(0.9D + level.random.nextDouble() * 0.5D);
            animal.getNavigation().moveTo(animal.getX() + flee.x * 6.0D, animal.getY(), animal.getZ() + flee.z * 6.0D, 1.35D);
            animal.setLastHurtByMob(watcher);

            if (level.random.nextInt(28) == 0) {
                animal.getJumpControl().jump();
            }

            if (animal instanceof Wolf wolf && distance < 36.0D && level.random.nextInt(90) == 0) {
                level.playSound(null, wolf.blockPosition(), SoundEvents.WOLF_HOWL, wolf.getSoundSource(), 1.0F, 0.55F + level.random.nextFloat() * 0.2F);
            }

            if (animal instanceof Horse horse && distance < 40.0D) {
                if (level.random.nextInt(50) == 0) {
                    horse.setDeltaMovement(horse.getDeltaMovement().add(0.0D, 0.55D, 0.0D));
                    horse.hurtMarked = true;
                } else if (level.random.nextInt(12) == 0) {
                    horse.getNavigation().stop();
                }
            }
        }

        for (Entity entity : level.getEntitiesOfClass(LivingEntity.class, box, e -> !(e instanceof Animal) && !(e instanceof WatcherEntity) && e.isAlive())) {
            if (entity.distanceTo(watcher) < 30.0D && level.random.nextInt(200) == 0) {
                Vec3 flee = entity.position().subtract(watcherPos).normalize();
                entity.setDeltaMovement(flee.scale(0.35D));
            }
        }
    }
}
