package com.tiestoettoet.create_train_parts.content.trains.turntable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.api.contraption.BlockMovementChecks;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.signal.TrackEdgePoint;
import com.simibubi.create.content.trains.track.TrackTargetingBehaviour;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencerInstructions;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TrainMigration;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.observer.TrackObserverBlock;
import com.simibubi.create.content.trains.signal.SignalBlock;
import com.simibubi.create.content.trains.station.StationBlock;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackShape;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.CenteredSideValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.tiestoettoet.create_train_parts.CreateTrainParts;
import com.tiestoettoet.create_train_parts.foundation.mixin.TrainAccessor;
import com.tiestoettoet.create_train_parts.foundation.mixin.TrainMigrationAccessor;
import com.tiestoettoet.create_train_parts.foundation.utility.CreateTrainPartsLang;

import net.createmod.catnip.data.Couple;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import com.simibubi.create.foundation.item.TooltipHelper;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Turns the straight track on top of it, a train standing on that track, and
 * the blocks within its radius glued to the middle of that track, or to
 * those: a station, signal or observer among them turns with its track.
 *
 * At rest the track is ordinary track. Once it gets rotation, the track within
 * its radius is lifted: taken out of the world, which takes it out of the
 * track graph, so Create detaches a train on it and remembers where its
 * wheels were. The track and the train are then turned, drawn by the
 * renderer and {@link TurntableHolds}. Where the rotation stops it carries on
 * to the next quarter turn with room for the track, lays the track down
 * there, and moves the train's remembered wheel positions along with it, so
 * Create puts the train back on the turned track.
 */
public class TrackTurntableBlockEntity extends KineticBlockEntity {

	/** Degrees a tick a turntable keeps turning at to the next stop once its rotation stops. */
	private static final float MIN_FINISHING_SPEED = .75f;
	/** How often the server tells the client how far it has turned, in ticks; the client works it out between. */
	private static final int SYNC_INTERVAL = 20;
	/** How far the client may be off before it takes the server's angle, in degrees. */
	private static final float RESYNC_ANGLE = 10;
	/** The largest radius it can be set to; Create draws its slider 2 pixels a value. */
	static final int MAX_RADIUS = 64;
	/** How far above or below the track glued blocks still turn. */
	private static final int MAX_GLUE_HEIGHT = 16;
	/** Where the turntable is, from the middle of the track. */
	/** The deck block between the turntable and the track, which always turns with it. */
	private static final BlockPos DECK = new BlockPos(0, -1, 0);
	/** The turntable itself, from the middle of the track. */
	private static final BlockPos TABLE = new BlockPos(0, -2, 0);

	/**
	 * A lifted block: where it was, from the middle of the track, what it
	 * was, and, on the server, its block entity's data.
	 */
	record Piece(BlockPos offset, BlockState state, @Nullable CompoundTag data) {

		boolean isTrack() {
			return state.getBlock() instanceof TrackBlock;
		}

	}

	private final List<Piece> pieces = new ArrayList<>();
	/**
	 * The marks of the stations, signals and observers lifted with their
	 * track, drawn on it while it turns: the track they mark, from the
	 * middle, the way they face along it, and what they are.
	 */
	record Marker(BlockPos track, boolean positive, TrackTargetingBehaviour.RenderedTrackOverlayType type) {}

	private final List<Marker> markers = new ArrayList<>();
	/**
	 * The blocks other than track lifted with it, as it was when they were
	 * lifted, and how far they have turned since: stopped at an eighth turn
	 * they stay lifted, drawn turned, as blocks can't stand there, while the
	 * track is laid down. They go down at the next quarter turn.
	 */
	private final List<Piece> carried = new ArrayList<>();
	private float carriedAngle;
	/**
	 * How far it stands turned since it was made active, as the track was
	 * last put down, in degrees: what it turns back from when made inactive
	 * or broken. The top of the bearing shows it.
	 */
	private float restAngle;
	/** Whether it turns: made so with an empty hand. */
	private boolean active;
	/** Made inactive while turned: turning back to where it was made active. */
	private boolean returning;
	/**
	 * How much further a sequenced gearshift's turn by angle may turn it, in
	 * degrees, or -1. The gearshift keeps its shaft turning a little longer
	 * than the angle takes, as a mechanical bearing stops by this itself: at
	 * high speed that is half a turn too far.
	 */
	private double sequencedAngleLimit = -1;
	/** Degrees a tick it turns back at, at least. */
	private static final float RETURN_SPEED = 2;
	/**
	 * The stations, signals and observers it carries that stand in the world
	 * while it is at an eighth turn, by where they were lifted from: put
	 * down on the block nearest, aimed at the diagonal track, so they work.
	 * They are lifted again with the track.
	 */
	private final Map<BlockPos, BlockPos> standing = new HashMap<>();
	/**
	 * The stations, signals and observers not on it that are aimed at its
	 * track, by where they are, and the piece of track they are aimed at,
	 * from the middle as it was lifted: aimed at it again where it stops.
	 */
	private final Map<BlockPos, BlockPos> followers = new HashMap<>();
	/**
	 * Sable sub-levels on the track when it was lifted, a Loconautics physics
	 * train say, held out of physics and turned with it; see
	 * {@link TurntableSable}. Let go of a little after the track is laid down,
	 * once it is in the track graph.
	 */
	@Nullable
	private Object sableRide;
	private int rideReleaseIn;
	/** How many ticks after the track is laid down they are let go of. */
	private static final int RIDE_STAYS = 5;
	/** How far from the track a station, signal or observer aimed at it is looked for. */
	private static final int FOLLOWER_RANGE = 16;
	/** The glue lifted with them, put down again turned. */
	private final List<AABB> liftedGlue = new ArrayList<>();
	private final Set<UUID> heldTrains = new HashSet<>();
	/**
	 * The trains a turn just put back, and how far it turned them, kept until
	 * the client is told: packets are made at the end of the tick.
	 */
	private final Set<UUID> releasedTrains = new HashSet<>();
	private float releasedAngle;
	/**
	 * Trains on track just laid down, held until the track graph has it:
	 * Create adds placed track to the graph a tick later, and a train that
	 * looks before then finds none, and waits two seconds to look again.
	 */
	private final Set<UUID> settlingTrains = new HashSet<>();
	private int settleTicks;
	private static final int MAX_SETTLE_TICKS = 40;
	private boolean turning;
	/** How far the lifted track has turned since it was lifted, in degrees, clockwise seen from above. */
	private float angle;
	private float prevAngle;
	private float lastStep;
	private int syncTimer;
	/** Tells the client to take the angle as sent, not only when far off. */
	private boolean forceAngle;
	/** Why the turntable would not start, as a lang key, or null. */
	@Nullable
	private String problem;
	/** The block it can't move, as a lang key, or null. */
	@Nullable
	private String problemBlock;

	ScrollValueBehaviour radius;
	TurntableStopsBehaviour stops;
	/**
	 * Whether this turn may stop every eighth turn, laying the track the
	 * other way, diagonal or straight: when set to, and nothing but the track
	 * and the deck under it turn, as glued blocks can't stand at an eighth.
	 */
	private boolean eighths;

	int getRadius() {
		return radius == null ? 0 : radius.getValue();
	}

	public TrackTurntableBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		radius = new ScrollValueBehaviour(CreateTrainPartsLang.translateDirect("track_turntable.radius"), this,
			new CenteredSideValueBoxTransform((state, side) -> side.getAxis() == Direction.Axis.Z) {
				// below the middle, clear of the bearing's band
				@Override
				protected Vec3 getSouthLocation() {
					return VecHelper.voxelSpace(8, 6, 15.5);
				}
			});
		radius.between(1, MAX_RADIUS);
		radius.value = 4;
		behaviours.add(radius);
		stops = new TurntableStopsBehaviour(
			CreateTrainPartsLang.translateDirect("track_turntable.stops"), this,
			new CenteredSideValueBoxTransform((state, side) -> side.getAxis() == Direction.Axis.X) {
				@Override
				protected Vec3 getSouthLocation() {
					return VecHelper.voxelSpace(8, 6, 15.5);
				}
			});
		behaviours.add(stops);
	}

	/** The middle of the track it turns: on the deck block on top of the turntable. */
	public BlockPos trackCenter() {
		return worldPosition.above(2);
	}

	Vec3 pivot() {
		return Vec3.atBottomCenterOf(trackCenter());
	}

	/** How far apart the angles it may stop at are, in degrees. */
	private float stopSize() {
		return eighths ? 45 : 90;
	}

	private float nearestStop(float angle) {
		return Math.round(angle / stopSize()) * stopSize();
	}

	/** Whether the track lies the other way at this stop: diagonal if it was straight, or straight. */
	private static boolean isEighth(float stop) {
		return Math.floorMod(Math.round(stop / 45), 2) == 1;
	}

	public boolean isTurning() {
		return turning;
	}

	List<Piece> pieces() {
		return pieces;
	}

	float getAngle(float partialTicks) {
		return Mth.lerp(partialTicks, prevAngle, angle);
	}

	/**
	 * Degrees a tick it turns at with this rotation, clockwise seen from
	 * above: the way a shaft turning clockwise, seen from above, turns it.
	 */
	private float stepFor(float speed) {
		return -convertToAngular(speed);
	}

	@Override
	public void tick() {
		super.tick();
		if (level == null || level.isClientSide)
			return;
		tickServer();
		if (level instanceof ServerLevel serverLevel)
			tickRide();
	}

	private void tickRide() {
		if (sableRide == null)
			return;
		if (turning)
			TurntableSable.turn(sableRide, prevAngle, angle);
		else if (--rideReleaseIn <= 0)
			releaseRide();
	}

	/** Lets go of the Sable sub-levels it holds, if any: the track is down again. */
	private void releaseRide() {
		TurntableSable.release(sableRide);
		sableRide = null;
	}

	private void tickServer() {
		prevAngle = angle;
		// the last turn's packet has gone out
		releasedTrains.clear();
		forceAngle = false;
		if (!settlingTrains.isEmpty()) {
			settle();
			return;
		}

		if (returning) {
			tickReturn();
			return;
		}

		float step = poweredStep();
		if (!turning) {
			if (step != 0)
				tryStart();
			else if (problem != null) {
				problem = null;
				sendData();
			}
			return;
		}

		boolean powered = step != 0;
		float finishing = Math.max(Math.abs(lastStep), MIN_FINISHING_SPEED);
		// stopped: it settles on the nearest quarter turn, back or on, as a
		// sequenced gearshift turning it a little past or short of one means
		float nearest = nearestStop(angle);
		boolean nearestFits = powered || fits(nearest);
		if (!powered && !nearestFits && nearest != skippedStop) {
			skippedStop = nearest;
			CreateTrainParts.LOGGER.info("Track turntable at {} can't stop at {}: {}", worldPosition, nearest, whyNot);
		}
		if (!powered && nearestFits) {
			if (Math.abs(nearest - angle) <= finishing) {
				angle = nearest;
				finish();
				return;
			}
			angle += Math.copySign(finishing, nearest - angle);
			for (UUID train : heldTrains)
				TurntableHolds.setAngle(false, train, angle);
			if (++syncTimer >= SYNC_INTERVAL) {
				syncTimer = 0;
				sendData();
			}
			return;
		}
		if (powered) {
			lastStep = step;
			useSequence(step);
		} else
			step = Math.copySign(finishing, lastStep == 0 ? 1 : lastStep);

		float next = angle + step;
		// a quarter turn passed this tick: stop there, if the rotation has
		// stopped and the track fits there
		float size = stopSize();
		float stop = step > 0 ? (float) Math.floor(next / size) * size : (float) Math.ceil(next / size) * size;
		boolean passesStop = step > 0 ? stop > angle : stop < angle;
		if (!powered && passesStop && fits(stop)) {
			angle = stop;
			finish();
			return;
		}
		if (!powered && passesStop && stop != skippedStop)
			CreateTrainParts.LOGGER.info("Track turntable at {} can't stop at {}: {}", worldPosition, stop, whyNot);
		angle = next;
		for (UUID train : heldTrains)
			TurntableHolds.setAngle(false, train, angle);
		// the client waits at a stop for this; it goes on past one with no room
		if (!powered && passesStop)
			forceAngle = true;
		if (forceAngle || ++syncTimer >= SYNC_INTERVAL) {
			syncTimer = 0;
			sendData();
		}
	}

	/**
	 * The client's own turning, between the angles the server sends: as the
	 * server turns, but going to the nearest quarter turn once the rotation
	 * stops, where the server will most likely lay the track down.
	 */
	void clientAdvance() {
		prevAngle = angle;
		if (!turning)
			return;
		float step = poweredStep();
		if (returning) {
			float target = returnGoal();
			float speed = returnSpeed();
			angle = Math.abs(target - angle) <= speed ? target : angle + Math.copySign(speed, target - angle);
		} else if (step != 0) {
			lastStep = step;
			useSequence(step);
			angle += step;
		} else {
			// to the nearest quarter turn, where the server will most likely stop
			float speed = Math.max(Math.abs(lastStep), MIN_FINISHING_SPEED);
			float stop = nearestStop(angle);
			angle = Math.abs(stop - angle) <= speed ? stop : angle + Math.copySign(speed, stop - angle);
		}
		for (UUID train : heldTrains)
			TurntableHolds.setAngle(true, train, angle);
	}

	/** How far its shaft turns it this tick: as far as a sequenced gearshift's angle still allows. */
	private float poweredStep() {
		if (!active || returning)
			return 0;
		float step = stepFor(getSpeed());
		if (sequencedAngleLimit >= 0)
			step = (float) Mth.clamp(step, -sequencedAngleLimit, sequencedAngleLimit);
		return step;
	}

	private void useSequence(float step) {
		if (sequencedAngleLimit < 0)
			return;
		sequencedAngleLimit = Math.max(0, sequencedAngleLimit - Math.abs(step));
		// the client stops where told, not a tick of its own on
		if (sequencedAngleLimit == 0 && level != null && !level.isClientSide)
			forceAngle = true;
	}

	@Override
	public void onSpeedChanged(float previousSpeed) {
		super.onSpeedChanged(previousSpeed);
		sequencedAngleLimit = -1;
		if (sequenceContext != null && sequenceContext.instruction() == SequencerInstructions.TURN_ANGLE)
			sequencedAngleLimit = sequenceContext.getEffectiveValue(getTheoreticalSpeed());
		if (level != null && !level.isClientSide)
			sendData();
	}

	/** Where it turns back to, from where the track was lifted: as it was when made active. */
	private float returnTarget() {
		float turned = restAngle % 360;
		if (turned > 180)
			turned -= 360;
		if (turned <= -180)
			turned += 360;
		return -turned;
	}

	/**
	 * The angle to turn back to from where it stands now: the return target, or
	 * whole turns from it, whichever is nearest. Left spinning for rounds, it
	 * turns back at most half a turn, not all of them.
	 */
	private float returnGoal() {
		float target = returnTarget();
		return target + 360 * Math.round((angle - target) / 360);
	}

	/** Back where it was made active: a whole number of turns, give or take a rounding. */
	private boolean isHome() {
		return Math.abs(returnTarget()) < 1e-3f;
	}

	/** How far the client may be off before it takes the server's angle: a tick or so apart is no reason to jump. */
	private float resyncAngle() {
		return Math.max(RESYNC_ANGLE, 2 * Math.abs(stepFor(getSpeed())));
	}

	private float returnSpeed() {
		return Math.max(Math.abs(lastStep), RETURN_SPEED);
	}

	/** Turns back to where it was made active, lifting the track first, then lets go. */
	private void tickReturn() {
		if (!turning) {
			if (isHome()) {
				returning = false;
				restAngle = 0;
				setChanged();
				sendData();
				return;
			}
			tryStart();
			if (!turning)
				return;
		}
		float target = returnGoal();
		float speed = returnSpeed();
		if (Math.abs(target - angle) <= speed) {
			if (fits(target)) {
				angle = target;
				finish();
			}
			return;
		}
		angle += Math.copySign(speed, target - angle);
		for (UUID train : heldTrains)
			TurntableHolds.setAngle(false, train, angle);
		if (++syncTimer >= SYNC_INTERVAL) {
			syncTimer = 0;
			sendData();
		}
	}

	/**
	 * An empty hand on it: inactive, it is made active, and where it stands
	 * is where it turns back to; active, it is made inactive, turning back
	 * there first.
	 */
	/** False if there is nothing to make active: no straight track on it, nor anything it carries. */
	boolean toggleActive() {
		if (!canToggle())
			return false;
		if (!active) {
			active = true;
			if (!turning)
				restAngle = 0;
		} else {
			active = false;
			if (turning || !isHome())
				returning = true;
		}
		setChanged();
		sendData();
		return true;
	}

	/** Whether a click would make it active, or inactive. */
	boolean canToggle() {
		return !returning && (active || hasStructure());
	}

	/** Straight track on top, the structure it turns, or what it still carries at a stop. */
	private boolean hasStructure() {
		if (isCarrying() || turning)
			return true;
		BlockPos center = trackCenter();
		return straightAxis(level.getBlockState(center)) != null && !hasCurves(center);
	}

	public boolean isActive() {
		return active;
	}

	/**
	 * Finds what is glued to the track, or the turntable or deck, and to
	 * that, within the radius: track into found, other blocks into others.
	 * False, with the problem set, if something there can't be turned.
	 */
	private boolean collectGlued(BlockPos center, Set<BlockPos> line, List<Piece> found, Set<SuperGlueEntity> glue,
		List<BlockPos> others, @Nullable String lastProblemBlock) {
		// glue on any of the track, or on the turntable itself, counts
		Set<BlockPos> reached = new HashSet<>(line);
		reached.add(TABLE);
		// the deck under the middle of the track turns with it, glued or not
		reached.add(DECK);
		BlockPos deckPos = center.offset(DECK);
		BlockState deck = level.getBlockState(deckPos);
		if (!deck.isAir() && !(deck.getBlock() instanceof LiquidBlock)) {
			if (!canLift(deck, deckPos)) {
				problemBlock = deck.getBlock().getDescriptionId();
				setProblem("track_turntable.unmovable");
				return false;
			}
			others.add(DECK);
		}
		ArrayDeque<BlockPos> frontier = new ArrayDeque<>(reached);
		while (!frontier.isEmpty()) {
			BlockPos from = frontier.poll();
			for (Direction direction : Direction.values()) {
				BlockPos offset = from.relative(direction);
				// not what drives it, under it
				boolean underneath = offset.getX() == 0 && offset.getZ() == 0 && offset.getY() < DECK.getY();
				if (reached.contains(offset) || underneath || Math.abs(offset.getY()) > MAX_GLUE_HEIGHT
					|| !inRadius(offset.getX(), offset.getZ(), radius.getValue()))
					continue;
				if (!SuperGlueEntity.isGlued(level, center.offset(from), direction, glue))
					continue;
				reached.add(offset);
				BlockPos pos = center.offset(offset);
				BlockState state = level.getBlockState(pos);
				if (state.isAir() || state.getBlock() instanceof LiquidBlock)
					continue;
				frontier.add(offset);
				if (line.contains(offset))
					continue;
				if (state.getBlock() instanceof TrackBlock) {
					if (straightAxis(state) == null || hasCurves(pos)) {
						setProblem("track_turntable.other_track");
						return false;
					}
					found.add(new Piece(offset, state, null));
					continue;
				}
				if (!canLift(state, pos)) {
					if (!state.getBlock().getDescriptionId().equals(lastProblemBlock))
						CreateTrainParts.LOGGER.info("Track turntable at {} can't move {} at {}", worldPosition,
							state, pos);
					problemBlock = state.getBlock().getDescriptionId();
					setProblem("track_turntable.unmovable");
					return false;
				}
				others.add(offset);
			}
		}

		return true;
	}

	/** Lifts the track and the train on it, if there is track and no train is in the way. */
	private void tryStart() {
		problem = null;
		String lastProblemBlock = problemBlock;
		problemBlock = null;
		BlockPos center = trackCenter();
		BlockState centerState = level.getBlockState(center);
		Vec3 axis = straightAxis(centerState);
		if (axis == null || hasCurves(center)) {
			setProblem("track_turntable.no_track");
			return;
		}

		// the straight track either way, as far as the radius
		List<Piece> found = new ArrayList<>();
		found.add(new Piece(BlockPos.ZERO, centerState, null));
		int stepX = (int) axis.x, stepZ = (int) axis.z;
		int ahead = 0, behind = 0;
		for (int sign : new int[] { 1, -1 })
			for (int i = 1; i <= radius.getValue(); i++) {
				BlockPos offset = new BlockPos(sign * i * stepX, 0, sign * i * stepZ);
				if (!inRadius(offset.getX(), offset.getZ(), radius.getValue()))
					break;
				BlockPos pos = center.offset(offset);
				BlockState state = level.getBlockState(pos);
				if (state != centerState || hasCurves(pos))
					break;
				found.add(new Piece(offset, state, null));
				if (sign > 0)
					ahead = i;
				else
					behind = i;
			}

		double step = Math.sqrt(axis.x * axis.x + axis.z * axis.z);
		// what is glued to the middle of the track, and to that, within the radius
		Set<BlockPos> line = new HashSet<>();
		for (Piece piece : found)
			line.add(piece.offset());
		Set<SuperGlueEntity> glue = new HashSet<>();
		List<BlockPos> others = new ArrayList<>();
		// what is already carried, held at an eighth turn, is all that goes with it
		if (!isCarrying())
			carriedAngle = 0;
		if (!isCarrying() && !collectGlued(center, line, found, glue, others, lastProblemBlock))
			return;

		// trains wholly on it go round with it; one only partly on it, or moving, holds it up
		Vec3 unit = new Vec3(axis.x / step, 0, axis.z / step);
		double front = (ahead + .5) * step + .01, back = (behind + .5) * step + .01;
		List<Train> onIt = new ArrayList<>();
		for (Train train : Create.RAILWAYS.trains.values()) {
			if (train.graph == null || train.invalid)
				continue;
			int total = 0, on = 0;
			for (TravellingPoint point : allPoints(train)) {
				if (point.node1 == null || point.edge == null)
					continue;
				if (!level.dimension().equals(point.node1.getLocation().getDimension()))
					continue;
				total++;
				if (isOnTrack(point.getPosition(train.graph), unit, front, back))
					on++;
			}
			if (on == 0)
				continue;
			if (on < total) {
				setProblem("track_turntable.train_overhangs");
				return;
			}
			if (Math.abs(train.speed) > 1e-4) {
				setProblem("track_turntable.train_moving");
				return;
			}
			onIt.add(train);
		}

		// it has to be able to stop at an eighth to put down what it carries from one
		eighths = isCarrying() || stops.get() == TurntableStops.EIGHTH && found.size() == line.size();
		pieces.clear();
		markers.clear();
		pieces.addAll(found);
		heldTrains.clear();
		for (Train train : onIt) {
			heldTrains.add(train.id);
			TurntableHolds.hold(false, train.id, pivot());
			train.speed = 0;
			train.targetSpeed = 0;
		}
		// Sable trains on the track go round with it, out of physics, held before it goes from under them
		releaseRide();
		if (level instanceof ServerLevel serverLevel) {
			double reach = getRadius() + .5;
			Object riders = TurntableSable.ridersIn(serverLevel, new AABB(center.getX() + .5 - reach, center.getY(),
				center.getZ() + .5 - reach, center.getX() + .5 + reach, center.getY() + 3, center.getZ() + .5 + reach));
			if (riders != null)
				sableRide = TurntableSable.hold(serverLevel, pivot(), riders);
		}
		for (Piece piece : pieces)
			level.setBlock(center.offset(piece.offset()), Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
		// taking the track away detached them; in case it somehow did not
		for (Train train : onIt)
			if (train.graph != null)
				train.detachFromTracks();
		liftOthers(center, others);
		liftStanding(center);
		findFollowers(center);
		CreateTrainParts.LOGGER.info("Track turntable at {} lifted {} track and {} glued blocks, with {} glue",
			worldPosition, pieces.size(), carried.size(), glue.size());
		for (SuperGlueEntity entity : glue) {
			liftedGlue.add(entity.getBoundingBox());
			entity.discard();
		}

		turning = true;
		skippedStop = Float.NaN;
		angle = prevAngle = 0;
		lastStep = stepFor(getSpeed());
		forceAngle = true;
		syncTimer = 0;
		setChanged();
		sendData();
	}

	private void setProblem(String key) {
		if (key.equals(problem))
			return;
		problem = key;
		sendData();
	}

	private boolean isOnTrack(Vec3 point, Vec3 unit, double front, double back) {
		Vec3 offset = point.subtract(pivot());
		if (Math.abs(offset.y) > 1.5)
			return false;
		double along = offset.x * unit.x + offset.z * unit.z;
		double across = Math.abs(offset.x * unit.z - offset.z * unit.x);
		return across < .75 && along <= front && along >= -back;
	}

	/** Whether the lifted track has room to be laid down turned this far. */
	private boolean fits(float stop) {
		BlockPos center = trackCenter();
		// what it carries goes down at a quarter turn, and stays lifted at an eighth
		float carriedStop = carriedAngle + stop;
		if (!isEighth(carriedStop)) {
			Rotation rotation = rotation(carriedStop);
			for (Piece piece : carried)
				if (!isFree(center.offset(piece.offset().rotate(rotation))))
					return false;
		}
		if (isEighth(stop))
			return fitsEighth(stop);
		Rotation rotation = rotation(stop);
		for (Piece piece : pieces)
			if (!isFree(center.offset(piece.offset().rotate(rotation))))
				return false;
		return true;
	}

	/** What kept it from stopping, for the log. */
	private String whyNot = "";
	/** The last stop it went past for want of room, so it is logged once. */
	private float skippedStop = Float.NaN;

	/** Whether a block can go here: nothing there, or something it may break out of the way. */
	private boolean isFree(BlockPos pos) {
		boolean free = level.isLoaded(pos) && (level.getBlockState(pos).canBeReplaced() || canBreak(pos));
		if (!free)
			whyNot = level.getBlockState(pos) + " at " + pos;
		return free;
	}

	private boolean isEmpty(BlockPos pos) {
		return level.isLoaded(pos) && level.getBlockState(pos).canBeReplaced();
	}

	private boolean canBreak(BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getDestroySpeed(level, pos) >= 0 && !(state.getBlock() instanceof TrackTurntableBlock);
	}

	/** Breaks what is in the way of a block going here, dropping it where it was. */
	private void clearFor(BlockPos pos) {
		if (!level.getBlockState(pos).canBeReplaced() && canBreak(pos))
			level.destroyBlock(pos, true);
	}

	/**
	 * Whether the track laid the other way at an eighth stop has room, and
	 * holds the trains on it: a diagonal line is a different length.
	 */
	private boolean fitsEighth(float stop) {
		BlockPos center = trackCenter();
		List<BlockPos> line = eighthLine(stop);
		for (BlockPos offset : line)
			if (!isFree(center.offset(offset)))
				return false;
		// how far the new line reaches from the middle, either way
		Vec3 axis = eighthAxis(stop);
		double reach = ((line.size() - 1) / 2 + .5) * axis.length();
		Vec3 pivot = pivot();
		for (UUID id : heldTrains) {
			Train train = Create.RAILWAYS.trains.get(id);
			if (train == null)
				continue;
			for (TrainMigration migration : ((TrainAccessor) train).createTrainParts$getMigratingPoints()) {
				Vec3 offset = ((TrainMigrationAccessor) migration).createTrainParts$getFallback().subtract(pivot);
				if (Math.sqrt(offset.x * offset.x + offset.z * offset.z) > reach + .01) {
					whyNot = "train " + train.name.getString() + " too long for the track";
					return false;
				}
			}
		}
		return true;
	}

	/** The line the track lies along when turned this far: its axis, a block's step. */
	private Vec3 eighthAxis(float stop) {
		Vec3 axis = straightAxis(pieces.get(0).state());
		Vec3 turned = TurntableHolds.rotate(axis == null ? new Vec3(0, 0, 1) : axis, Vec3.ZERO, stop);
		double longest = Math.max(Math.abs(turned.x), Math.abs(turned.z));
		return new Vec3(Math.round(turned.x / longest), 0, Math.round(turned.z / longest));
	}

	/**
	 * Where the track goes at an eighth stop, from the middle: the line
	 * through it the other way, as far as the radius. The middle comes first
	 * and the furthest last.
	 */
	private List<BlockPos> eighthLine(float stop) {
		Vec3 axis = eighthAxis(stop);
		int stepX = (int) axis.x, stepZ = (int) axis.z;
		List<BlockPos> line = new ArrayList<>();
		line.add(BlockPos.ZERO);
		for (int i = 1; inRadius(i * stepX, i * stepZ, getRadius()); i++) {
			line.add(new BlockPos(-i * stepX, 0, -i * stepZ));
			line.add(new BlockPos(i * stepX, 0, i * stepZ));
		}
		return line;
	}

	private BlockState eighthTrack(float stop) {
		Vec3 axis = eighthAxis(stop);
		TrackShape shape = axis.x == 0 ? TrackShape.ZO
			: axis.z == 0 ? TrackShape.XO : axis.x * axis.z > 0 ? TrackShape.PD : TrackShape.ND;
		return pieces.get(0).state().setValue(TrackBlock.SHAPE, shape);
	}

	/**
	 * Lifts the blocks other than track, as Create's contraptions do. Their
	 * track went first: a station, signal or observer on it has been told,
	 * and keeps what it was, its name, to be put on the turned track.
	 */
	private void liftOthers(BlockPos center, List<BlockPos> others) {
		List<Piece> lifted = new ArrayList<>();
		for (BlockPos offset : others) {
			BlockPos pos = center.offset(offset);
			BlockState state = level.getBlockState(pos);
			if (state.isAir() || state.getBlock() instanceof LiquidBlock)
				continue;
			BlockEntity be = level.getBlockEntity(pos);
			if (be != null) {
				addMarker(center, pos, state);
				letGoOfTrack(pos);
			}
			lifted.add(new Piece(offset, state, be == null ? null : be.saveWithFullMetadata(level.registryAccess())));
		}
		for (boolean brittles : new boolean[] { true, false })
			for (Piece piece : lifted) {
				if (brittles != BlockMovementChecks.isBrittle(piece.state()))
					continue;
				BlockPos pos = center.offset(piece.offset());
				level.removeBlockEntity(pos);
				int flags = Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE
					| Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE;
				BlockState state = piece.state();
				boolean wet = state.getBlock() instanceof SimpleWaterloggedBlock
					&& state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED);
				level.setBlock(pos, wet ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), flags);
			}
		carried.addAll(lifted);
		collisionCache = null;
	}

	/** Remembers the mark a station, signal or observer makes on lifted track. */
	private void addMarker(BlockPos center, BlockPos pos, BlockState state) {
		TrackTargetingBehaviour<?> target = BlockEntityBehaviour.get(level, pos, TrackTargetingBehaviour.TYPE);
		if (target == null || target.isOnCurve())
			return;
		TrackTargetingBehaviour.RenderedTrackOverlayType type;
		if (state.getBlock() instanceof StationBlock)
			type = TrackTargetingBehaviour.RenderedTrackOverlayType.STATION;
		else if (state.getBlock() instanceof SignalBlock)
			type = TrackTargetingBehaviour.RenderedTrackOverlayType.SIGNAL;
		else if (state.getBlock() instanceof TrackObserverBlock)
			type = TrackTargetingBehaviour.RenderedTrackOverlayType.OBSERVER;
		else
			return;
		BlockPos track = target.getGlobalPosition().subtract(center);
		for (Piece piece : pieces)
			if (piece.isTrack() && piece.offset().equals(track)) {
				markers.add(new Marker(track, target.getTargetDirection() == Direction.AxisDirection.POSITIVE, type));
				return;
			}
	}

	List<Marker> markers() {
		return markers;
	}

	/**
	 * A station, signal or observer whose track is not on the turntable is
	 * taken off it, keeping what it was, as if its track had gone.
	 */
	private void letGoOfTrack(BlockPos pos) {
		TrackTargetingBehaviour<?> target = BlockEntityBehaviour.get(level, pos, TrackTargetingBehaviour.TYPE);
		if (target == null || target.getEdgePoint() == null)
			return;
		TrackEdgePoint point = target.getEdgePoint();
		point.invalidate(level);
		for (TrackGraph graph : Create.RAILWAYS.trackNetworks.values())
			if (graph.removePoint(point.getType(), point.getId()) != null)
				break;
	}

	/** Lays the track down turned, and puts the trains on it back on it. */
	private void finish() {
		layDown();
	}

	private void layDown() {
		// held exactly where it stops until the track laid down is in the graph
		TurntableSable.stopAt(sableRide, angle);
		rideReleaseIn = RIDE_STAYS;
		Rotation rotation = rotation(angle);
		BlockPos center = trackCenter();
		if (isEighth(angle)) {
			BlockState track = eighthTrack(angle);
			for (BlockPos offset : eighthLine(angle)) {
				clearFor(center.offset(offset));
				level.setBlock(center.offset(offset), track, Block.UPDATE_ALL);
			}
		} else {
			for (Piece piece : pieces)
				clearFor(center.offset(piece.offset().rotate(rotation)));
			for (Piece piece : pieces)
				level.setBlock(center.offset(piece.offset().rotate(rotation)), piece.state().rotate(rotation),
					Block.UPDATE_ALL);
		}
		aimFollowers(angle);
		restAngle = (restAngle + angle) % 360;
		carriedAngle += angle;
		if (!isEighth(carriedAngle))
			putDownCarried(carriedAngle);
		else if (isEighth(angle))
			standUp(carriedAngle, eighthLine(angle));

		Vec3 pivot = pivot();
		for (UUID id : heldTrains) {
			Train train = Create.RAILWAYS.trains.get(id);
			if (train == null || train.graph != null) {
				TurntableHolds.release(false, id, angle);
				continue;
			}
			for (TrainMigration migration : ((TrainAccessor) train).createTrainParts$getMigratingPoints())
				turn((TrainMigrationAccessor) migration, pivot, angle);
			// still turned this far until it is back on the track
			TurntableHolds.setAngle(false, id, angle);
			settlingTrains.add(id);
		}
		settleTicks = 0;

		turning = false;
		eighths = false;
		pieces.clear();
		markers.clear();
		// the client keeps them turned this far until their new positions arrive
		releasedTrains.addAll(heldTrains);
		releasedAngle = angle;
		heldTrains.clear();
		angle = prevAngle = 0;
		lastStep = 0;
		setChanged();
		sendData();
	}

	/** Puts what it carries down, and its glue, turned this far from where they were lifted. */
	private void putDownCarried(float turned) {
		collisionCache = null;
		Rotation rotation = rotation(turned);
		BlockPos center = trackCenter();
		StructureTransform transform = new StructureTransform(center, Direction.Axis.Y, rotation, Mirror.NONE);
		Vec3 pivot = pivot();
		for (AABB box : liftedGlue) {
			Vec3 a = snap(TurntableHolds.rotate(new Vec3(box.minX, box.minY, box.minZ), pivot, turned));
			Vec3 b = snap(TurntableHolds.rotate(new Vec3(box.maxX, box.maxY, box.maxZ), pivot, turned));
			level.addFreshEntity(new SuperGlueEntity(level, new AABB(a, b)));
		}
		liftedGlue.clear();
		for (boolean brittles : new boolean[] { false, true })
			for (Piece piece : carried)
				if (brittles == BlockMovementChecks.isBrittle(piece.state()))
					place(center.offset(piece.offset().rotate(rotation)), transform.apply(piece.state()), piece.data(),
						transform);
		carried.clear();
		carriedAngle = 0;
	}

	/**
	 * Puts the stations, signals and observers it carries down at an eighth
	 * turn: each on the block nearest where it is turned to, if free, aimed
	 * at the piece of the diagonal track nearest where its track turned to.
	 */
	private void standUp(float turned, List<BlockPos> line) {
		BlockPos center = trackCenter();
		Vec3 pivot = pivot();
		Set<BlockPos> taken = new HashSet<>();
		for (BlockPos offset : line)
			taken.add(center.offset(offset));
		for (Piece piece : carried) {
			Block block = piece.state().getBlock();
			CompoundTag data = piece.data();
			if (data == null || !data.contains("TargetTrack")
				|| !(block instanceof StationBlock || block instanceof SignalBlock || block instanceof TrackObserverBlock))
				continue;
			BlockPos from = center.offset(piece.offset());
			BlockPos pos = BlockPos.containing(TurntableHolds.rotate(Vec3.atCenterOf(from), pivot, turned));
			if (taken.contains(pos) || !isEmpty(pos)) {
				CreateTrainParts.LOGGER.info("Track turntable at {} has no room to put {} down at {}", worldPosition,
					block.getName().getString(), pos);
				continue;
			}
			BlockPos target = from.offset(NbtUtils.readBlockPos(data, "TargetTrack").orElse(BlockPos.ZERO));
			if (target.getY() != center.getY())
				continue;
			Vec3 targetTurned = TurntableHolds.rotate(Vec3.atCenterOf(target), pivot, turned);
			BlockPos aim = null;
			for (BlockPos offset : line) {
				BlockPos track = center.offset(offset);
				if (aim == null || Vec3.atCenterOf(track).distanceToSqr(targetTurned) < Vec3.atCenterOf(aim)
					.distanceToSqr(targetTurned))
					aim = track;
			}
			CompoundTag tag = data.copy();
			tag.put("TargetTrack", NbtUtils.writeBlockPos(aim.subtract(pos)));
			tag.putUUID("Id", UUID.randomUUID());
			tag.remove("Bezier");
			// the way it faced along its track, turned: Create flips it if it lies the other way
			if (tag.contains("PrevAxis")) {
				Vec3 prev = VecHelper.readNBT(tag.getList("PrevAxis", Tag.TAG_DOUBLE));
				tag.put("RotatedAxis", VecHelper.writeNBT(TurntableHolds.rotate(prev, Vec3.ZERO, turned)));
			}
			tag.putInt("x", pos.getX());
			tag.putInt("y", pos.getY());
			tag.putInt("z", pos.getZ());
			level.setBlock(pos, piece.state(), Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL);
			BlockEntity be = level.getBlockEntity(pos);
			if (be != null)
				be.loadWithComponents(tag, level.registryAccess());
			standing.put(piece.offset(), pos);
			collisionCache = null;
			taken.add(pos);
			CreateTrainParts.LOGGER.info("Track turntable at {} put {} down at {}, aimed at {}", worldPosition,
				block.getName().getString(), pos, aim);
		}
	}

	/**
	 * Lifts the stations, signals and observers standing at an eighth turn
	 * again, keeping what they are now, as their names, for putting them
	 * down. One broken meanwhile is gone.
	 */
	private void liftStanding(BlockPos center) {
		for (Map.Entry<BlockPos, BlockPos> entry : standing.entrySet()) {
			BlockPos pos = entry.getValue();
			for (int i = 0; i < carried.size(); i++) {
				Piece piece = carried.get(i);
				if (!piece.offset().equals(entry.getKey()))
					continue;
				BlockState state = level.getBlockState(pos);
				if (state.getBlock() != piece.state().getBlock()) {
					carried.remove(i);
					break;
				}
				addMarker(center, pos, state);
				letGoOfTrack(pos);
				BlockEntity be = level.getBlockEntity(pos);
				CompoundTag data = piece.data();
				if (be != null && data != null) {
					CompoundTag now = be.saveWithFullMetadata(level.registryAccess());
					data = data.copy();
					if (now.contains("Migrate"))
						data.put("Migrate", now.getCompound("Migrate"));
					carried.set(i, new Piece(piece.offset(), piece.state(), data));
				}
				level.removeBlockEntity(pos);
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_MOVE_BY_PISTON
					| Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
				break;
			}
		}
		standing.clear();
		collisionCache = null;
	}

	/** Where what it carries stands in the world, by where it was lifted from: not drawn. */
	java.util.Collection<BlockPos> standingPieces() {
		return standing.keySet();
	}

	/** Finds the stations, signals and observers left standing that are aimed at the lifted track. */
	private void findFollowers(BlockPos center) {
		followers.clear();
		Set<BlockPos> track = new HashSet<>();
		for (Piece piece : pieces)
			track.add(center.offset(piece.offset()));
		int reach = getRadius() + FOLLOWER_RANGE;
		for (int cx = (center.getX() - reach) >> 4; cx <= (center.getX() + reach) >> 4; cx++)
			for (int cz = (center.getZ() - reach) >> 4; cz <= (center.getZ() + reach) >> 4; cz++) {
				if (!level.hasChunk(cx, cz))
					continue;
				for (BlockEntity be : level.getChunk(cx, cz).getBlockEntities().values()) {
					TrackTargetingBehaviour<?> target = BlockEntityBehaviour.get(be, TrackTargetingBehaviour.TYPE);
					if (target == null || target.getTargetBezier() != null || !track.contains(target.getGlobalPosition()))
						continue;
					BlockPos pos = be.getBlockPos();
					addMarker(center, pos, be.getBlockState());
					letGoOfTrack(pos);
					followers.put(pos, target.getGlobalPosition().subtract(center));
				}
			}
	}

	/**
	 * Aims the stations, signals and observers aimed at the track at the
	 * same piece of it where it stopped, turned this far: at an eighth, at
	 * the piece of the diagonal track nearest it. Create puts them on it.
	 */
	private void aimFollowers(float turned) {
		BlockPos center = trackCenter();
		Vec3 pivot = pivot();
		List<BlockPos> line = isEighth(turned) ? eighthLine(turned) : null;
		Rotation rotation = rotation(turned);
		for (Map.Entry<BlockPos, BlockPos> entry : followers.entrySet()) {
			BlockPos pos = entry.getKey();
			BlockEntity be = level.getBlockEntity(pos);
			if (be == null || BlockEntityBehaviour.get(be, TrackTargetingBehaviour.TYPE) == null)
				continue;
			BlockPos aim;
			if (line == null)
				aim = center.offset(entry.getValue().rotate(rotation));
			else {
				Vec3 turnedTo = TurntableHolds.rotate(Vec3.atCenterOf(center.offset(entry.getValue())), pivot, turned);
				aim = null;
				for (BlockPos offset : line) {
					BlockPos cell = center.offset(offset);
					if (aim == null
						|| Vec3.atCenterOf(cell).distanceToSqr(turnedTo) < Vec3.atCenterOf(aim).distanceToSqr(turnedTo))
						aim = cell;
				}
			}
			CompoundTag tag = be.saveWithFullMetadata(level.registryAccess());
			tag.put("TargetTrack", NbtUtils.writeBlockPos(aim.subtract(pos)));
			if (tag.contains("PrevAxis")) {
				Vec3 prev = VecHelper.readNBT(tag.getList("PrevAxis", Tag.TAG_DOUBLE));
				tag.put("RotatedAxis", VecHelper.writeNBT(TurntableHolds.rotate(prev, Vec3.ZERO, turned)));
			}
			be.loadWithComponents(tag, level.registryAccess());
			be.setChanged();
			if (be instanceof com.simibubi.create.foundation.blockEntity.SmartBlockEntity smart)
				smart.sendData();
			CreateTrainParts.LOGGER.info("Track turntable at {} aimed {} at {} again, at {}", worldPosition,
				be.getBlockState().getBlock().getName().getString(), pos, aim);
		}
		followers.clear();
	}

	@Nullable
	private List<AABB> collisionCache;
	private float collisionCacheAngle;

	/** What entities collide with of the blocks it carries, as they are turned now. */
	List<AABB> collisionBoxes() {
		float turned = getCarriedAngle(0);
		List<AABB> cache = collisionCache;
		if (cache == null || collisionCacheAngle != turned) {
			cache = TurntableColliders.boxes(this, turned);
			collisionCache = cache;
			collisionCacheAngle = turned;
		}
		return cache;
	}

	/** Whether it holds blocks or glue lifted at an eighth turn. */
	private boolean isCarrying() {
		return !carried.isEmpty() || !liftedGlue.isEmpty();
	}

	List<Piece> carried() {
		return carried;
	}

	/** How far the top of the bearing is turned, in degrees. */
	float getBearingAngle(float partialTicks) {
		return restAngle + (turning ? getAngle(partialTicks) : 0);
	}

	/** How far what it carries is turned, in degrees, from where it was lifted. */
	float getCarriedAngle(float partialTicks) {
		return carriedAngle + (turning ? getAngle(partialTicks) : 0);
	}

	/**
	 * Lets go of the trains once the track graph has the track laid down
	 * under them; they get back on it right after, when trains tick.
	 */
	private void settle() {
		settleTicks++;
		for (java.util.Iterator<UUID> iterator = settlingTrains.iterator(); iterator.hasNext();) {
			UUID id = iterator.next();
			Train train = Create.RAILWAYS.trains.get(id);
			boolean ready = train == null || train.graph != null || fitsGraph(train);
			if (!ready && settleTicks < MAX_SETTLE_TICKS)
				continue;
			if (!ready)
				CreateTrainParts.LOGGER.warn("Track turntable at {} found no track for train {} after turning",
					worldPosition, train.name.getString());
			TurntableHolds.release(false, id, 0);
			iterator.remove();
		}
	}

	/** Whether every point of a detached train finds its track in one graph, as Create will look for it. */
	private static boolean fitsGraph(Train train) {
		List<TrainMigration> migrations = ((TrainAccessor) train).createTrainParts$getMigratingPoints();
		for (com.simibubi.create.content.trains.graph.TrackGraph graph : Create.RAILWAYS.trackNetworks.values()) {
			boolean all = !migrations.isEmpty();
			for (TrainMigration migration : migrations)
				if (migration.tryMigratingTo(graph) == null) {
					all = false;
					break;
				}
			if (all)
				return true;
		}
		return false;
	}

	/**
	 * Turns where a detached train point will look for its track: its old
	 * track's ends, and where on it the point was, which Create falls back to
	 * on straight track. The point is found again on the turned track.
	 */
	private static void turn(TrainMigrationAccessor migration, Vec3 pivot, float angle) {
		Couple<TrackNodeLocation> locations = migration.createTrainParts$getLocations();
		migration.createTrainParts$setLocations(locations.map(location -> {
			TrackNodeLocation turned = new TrackNodeLocation(TurntableHolds.rotate(location.getLocation(), pivot, angle))
				.in(location.getDimension());
			turned.yOffsetPixels = location.yOffsetPixels;
			return turned;
		}));
		migration.createTrainParts$setFallback(TurntableHolds.rotate(migration.createTrainParts$getFallback(), pivot, angle));
	}

	/** Puts a lifted block back, turned, as Create's contraptions do. */
	private void place(BlockPos pos, BlockState state, @Nullable CompoundTag data, StructureTransform transform) {
		clearFor(pos);
		BlockState there = level.getBlockState(pos);
		if (!there.canBeReplaced()) {
			Block.dropResources(state, level, pos);
			return;
		}
		if (state.getBlock() instanceof SimpleWaterloggedBlock && state.hasProperty(BlockStateProperties.WATERLOGGED))
			state = state.setValue(BlockStateProperties.WATERLOGGED, level.getFluidState(pos).getType() == Fluids.WATER);
		for (Direction face : Direction.values())
			state = state.updateShape(face, level.getBlockState(pos.relative(face)), level, pos, pos.relative(face));
		level.setBlock(pos, state, Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL);
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null || data == null)
			return;
		CompoundTag tag = data.copy();
		tag.putInt("x", pos.getX());
		tag.putInt("y", pos.getY());
		tag.putInt("z", pos.getZ());
		be.loadWithComponents(tag, level.registryAccess());
		transform.apply(be);
		TrackTargetingBehaviour<?> target = BlockEntityBehaviour.get(be, TrackTargetingBehaviour.TYPE);
		if (target != null)
			CreateTrainParts.LOGGER.info("Track turntable at {} turned {} to {}, aimed at {}, which is {}track",
				worldPosition, state.getBlock().getName().getString(), pos, target.getGlobalPosition(),
				target.hasValidTrack() ? "" : "not ");
	}

	/** Glue lies on block edges; turning it a quarter turn about a block's middle keeps it there. */
	private static Vec3 snap(Vec3 corner) {
		return new Vec3(Math.round(corner.x), Math.round(corner.y), Math.round(corner.z));
	}

	/**
	 * Whether a glued block can be lifted. As Create's contraptions decide,
	 * but for stations, which they never move as they don't keep them on
	 * their track: the turntable does. One putting a train together waits.
	 */
	private boolean canLift(BlockState state, BlockPos pos) {
		if (state.getBlock() instanceof TrackTurntableBlock || state.getDestroySpeed(level, pos) < 0)
			return false;
		if (state.getBlock() instanceof StationBlock)
			return !state.getValue(StationBlock.ASSEMBLING);
		return BlockMovementChecks.isMovementAllowed(state, level, pos);
	}

	/** Whether a block this far from the middle of the track, across, is within a radius. */
	static boolean inRadius(int dx, int dz, int radius) {
		return dx * dx + dz * dz <= (radius + .5) * (radius + .5);
	}

	private static Rotation rotation(float angle) {
		return switch (Math.floorMod(Math.round(angle / 90), 4)) {
			case 1 -> Rotation.CLOCKWISE_90;
			case 2 -> Rotation.CLOCKWISE_180;
			case 3 -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		};
	}

	/** Which way a straight, flat track runs, a block's step along it, or null for any other block. */
	@Nullable
	private static Vec3 straightAxis(BlockState state) {
		if (!(state.getBlock() instanceof TrackBlock) || !state.hasProperty(TrackBlock.SHAPE))
			return null;
		TrackShape shape = state.getValue(TrackBlock.SHAPE);
		return switch (shape) {
			case ZO -> new Vec3(0, 0, 1);
			case XO -> new Vec3(1, 0, 0);
			case PD -> new Vec3(1, 0, 1);
			case ND -> new Vec3(-1, 0, 1);
			default -> null;
		};
	}

	/** Whether track leaves this block as a curve, which can't be turned with it. */
	private boolean hasCurves(BlockPos pos) {
		return level.getBlockEntity(pos) instanceof TrackBlockEntity track && !track.getConnections().isEmpty();
	}

	private static List<TravellingPoint> allPoints(Train train) {
		List<TravellingPoint> points = new ArrayList<>();
		train.forEachTravellingPoint(points::add);
		return points;
	}

	@Override
	public void destroy() {
		super.destroy();
		if (level != null && !level.isClientSide) {
			// broken while turned: all back where it was made active, at once
			if (!turning && !isHome())
				tryStart();
			if (turning) {
				float target = returnGoal();
				if (fits(target)) {
					angle = target;
					layDown();
				} else
					for (UUID id : heldTrains)
						TurntableHolds.release(false, id, angle);
			}
			releaseRide();
			// nothing will tick to let go of them once the track is down
			for (UUID id : settlingTrains)
				TurntableHolds.release(false, id, 0);
			settlingTrains.clear();
		}
		// broken while holding blocks at an eighth: down at the quarter turn before
		if (level != null && !level.isClientSide && isCarrying()) {
			// those standing stay where they stand
			carried.removeIf(piece -> standing.containsKey(piece.offset()));
			standing.clear();
		}
		if (level != null && !level.isClientSide && isCarrying())
			putDownCarried(Math.round((carriedAngle + (turning ? angle : 0)) / 90) * 90f);
	}

	@Override
	public void invalidate() {
		super.invalidate();
		TurntableColliders.remove(this);
		if (level != null && level.isClientSide) {
			TurntableHolds.removeClientTable(this);
			for (UUID id : heldTrains)
				TurntableHolds.release(true, id, angle);
		}
	}

	@Override
	public void onLoad() {
		super.onLoad();
		TurntableColliders.add(this);
		// turning when the world was saved: hold its trains again
		if (level != null && !level.isClientSide && turning)
			for (UUID id : heldTrains) {
				TurntableHolds.hold(false, id, pivot());
				TurntableHolds.setAngle(false, id, angle);
			}
	}

	@Override
	protected AABB createRenderBoundingBox() {
		return new AABB(worldPosition).inflate(radius == null ? MAX_RADIUS : radius.getValue() * 1.5 + 2);
	}

	/**
	 * As the windmill bearing: inactive, with something to turn, a hint on how to
	 * make it active shows even without goggles. Goggles show more besides.
	 */
	@Override
	public boolean addToTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		if (super.addToTooltip(tooltip, isPlayerSneaking))
			return true;
		if (isPlayerSneaking || active || !canToggle())
			return false;
		CreateTrainPartsLang.translate("hint.inactive_turntable.title")
			.style(ChatFormatting.GOLD)
			.forGoggles(tooltip);
		for (Component line : TooltipHelper.cutTextComponent(
			CreateTrainPartsLang.translateDirect("hint.inactive_turntable"), FontHelper.Palette.GRAY_AND_WHITE))
			CreateTrainPartsLang.builder().add(line).forGoggles(tooltip);
		return true;
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		boolean added = super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateTrainPartsLang.translate(returning ? "track_turntable.returning"
				: active ? "track_turntable.active" : "track_turntable.inactive")
			.style(active && !returning ? ChatFormatting.GREEN : ChatFormatting.GRAY)
			.forGoggles(tooltip);
		added = true;
		if (problem == null || turning)
			return added;
		CreateTrainPartsLang.translate(problem)
			.style(ChatFormatting.GOLD)
			.forGoggles(tooltip);
		if (problemBlock != null)
			CreateTrainPartsLang.builder()
				.add(Component.translatable(problemBlock))
				.style(ChatFormatting.GRAY)
				.forGoggles(tooltip, 1);
		return true;
	}

	@Override
	protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(tag, registries, clientPacket);
		tag.putBoolean("Turning", turning);
		tag.putFloat("Angle", angle);
		tag.putFloat("LastStep", lastStep);
		if (eighths)
			tag.putBoolean("Eighths", true);
		if (clientPacket && forceAngle)
			tag.putBoolean("ForceAngle", true);
		if (problem != null)
			tag.putString("Problem", problem);
		if (problemBlock != null)
			tag.putString("ProblemBlock", problemBlock);
		ListTag pieceList = new ListTag();
		for (Piece piece : pieces) {
			CompoundTag pieceTag = new CompoundTag();
			pieceTag.put("Offset", NbtUtils.writeBlockPos(piece.offset()));
			pieceTag.put("State", NbtUtils.writeBlockState(piece.state()));
			if (!clientPacket && piece.data() != null)
				pieceTag.put("Data", piece.data());
			pieceList.add(pieceTag);
		}
		tag.put("Pieces", pieceList);
		tag.put("Carried", writePieces(carried, clientPacket));
		tag.putFloat("CarriedAngle", carriedAngle);
		tag.putFloat("RestAngle", restAngle);
		tag.putBoolean("Active", active);
		tag.putBoolean("Returning", returning);
		if (sequencedAngleLimit >= 0)
			tag.putDouble("SequencedAngleLimit", sequencedAngleLimit);
		ListTag standingList = new ListTag();
		standing.forEach((offset, pos) -> {
			CompoundTag entry = new CompoundTag();
			entry.put("Offset", NbtUtils.writeBlockPos(offset));
			entry.put("Pos", NbtUtils.writeBlockPos(pos));
			standingList.add(entry);
		});
		tag.put("Standing", standingList);
		if (!clientPacket && !followers.isEmpty()) {
			ListTag followerList = new ListTag();
			followers.forEach((pos, track) -> {
				CompoundTag entry = new CompoundTag();
				entry.put("Pos", NbtUtils.writeBlockPos(pos));
				entry.put("Track", NbtUtils.writeBlockPos(track));
				followerList.add(entry);
			});
			tag.put("Followers", followerList);
		}
		ListTag markerList = new ListTag();
		for (Marker marker : markers) {
			CompoundTag markerTag = new CompoundTag();
			markerTag.put("Track", NbtUtils.writeBlockPos(marker.track()));
			markerTag.putBoolean("Positive", marker.positive());
			markerTag.putInt("Type", marker.type().ordinal());
			markerList.add(markerTag);
		}
		tag.put("Markers", markerList);
		if (!clientPacket && !liftedGlue.isEmpty()) {
			ListTag glueList = new ListTag();
			for (AABB box : liftedGlue) {
				CompoundTag boxTag = new CompoundTag();
				SuperGlueEntity.writeBoundingBox(boxTag, box);
				glueList.add(boxTag);
			}
			tag.put("Glue", glueList);
		}
		ListTag trains = new ListTag();
		for (UUID id : heldTrains)
			trains.add(NbtUtils.createUUID(id));
		tag.put("Trains", trains);
		if (clientPacket && !releasedTrains.isEmpty()) {
			ListTag released = new ListTag();
			for (UUID id : releasedTrains)
				released.add(NbtUtils.createUUID(id));
			tag.put("Released", released);
			tag.putFloat("ReleasedAngle", releasedAngle);
		}
	}

	private static ListTag writePieces(List<Piece> list, boolean clientPacket) {
		ListTag tags = new ListTag();
		for (Piece piece : list) {
			CompoundTag pieceTag = new CompoundTag();
			pieceTag.put("Offset", NbtUtils.writeBlockPos(piece.offset()));
			pieceTag.put("State", NbtUtils.writeBlockState(piece.state()));
			if (!clientPacket && piece.data() != null)
				pieceTag.put("Data", piece.data());
			tags.add(pieceTag);
		}
		return tags;
	}

	private static List<Piece> readPieces(ListTag tags, HolderLookup.Provider registries) {
		List<Piece> list = new ArrayList<>();
		for (Tag t : tags) {
			CompoundTag pieceTag = (CompoundTag) t;
			list.add(new Piece(NbtUtils.readBlockPos(pieceTag, "Offset").orElse(BlockPos.ZERO),
				NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), pieceTag.getCompound("State")),
				pieceTag.contains("Data") ? pieceTag.getCompound("Data") : null));
		}
		return list;
	}

	@Override
	protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(tag, registries, clientPacket);
		Set<UUID> wasHeld = new HashSet<>(heldTrains);

		boolean wasTurning = turning;
		turning = tag.getBoolean("Turning");
		float newAngle = tag.getFloat("Angle");
		if (!clientPacket || !turning || !wasTurning)
			lastStep = tag.getFloat("LastStep");
		eighths = tag.getBoolean("Eighths");
		problem = tag.contains("Problem") ? tag.getString("Problem") : null;
		problemBlock = tag.contains("ProblemBlock") ? tag.getString("ProblemBlock") : null;
		pieces.clear();
		for (Tag t : tag.getList("Pieces", Tag.TAG_COMPOUND)) {
			CompoundTag pieceTag = (CompoundTag) t;
			pieces.add(new Piece(NbtUtils.readBlockPos(pieceTag, "Offset").orElse(BlockPos.ZERO),
				NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), pieceTag.getCompound("State")),
				pieceTag.contains("Data") ? pieceTag.getCompound("Data") : null));
		}
		collisionCache = null;
		carried.clear();
		carried.addAll(readPieces(tag.getList("Carried", Tag.TAG_COMPOUND), registries));
		carriedAngle = tag.getFloat("CarriedAngle");
		restAngle = tag.getFloat("RestAngle");
		active = tag.getBoolean("Active");
		returning = tag.getBoolean("Returning");
		sequencedAngleLimit = tag.contains("SequencedAngleLimit") ? tag.getDouble("SequencedAngleLimit") : -1;
		standing.clear();
		for (Tag t : tag.getList("Standing", Tag.TAG_COMPOUND)) {
			CompoundTag entry = (CompoundTag) t;
			standing.put(NbtUtils.readBlockPos(entry, "Offset").orElse(BlockPos.ZERO),
				NbtUtils.readBlockPos(entry, "Pos").orElse(BlockPos.ZERO));
		}
		if (!clientPacket) {
			followers.clear();
			for (Tag t : tag.getList("Followers", Tag.TAG_COMPOUND)) {
				CompoundTag entry = (CompoundTag) t;
				followers.put(NbtUtils.readBlockPos(entry, "Pos").orElse(BlockPos.ZERO),
					NbtUtils.readBlockPos(entry, "Track").orElse(BlockPos.ZERO));
			}
			liftedGlue.clear();
			for (Tag t : tag.getList("Glue", Tag.TAG_COMPOUND))
				liftedGlue.add(SuperGlueEntity.readBoundingBox((CompoundTag) t));
		}
		markers.clear();
		TrackTargetingBehaviour.RenderedTrackOverlayType[] types = TrackTargetingBehaviour.RenderedTrackOverlayType.values();
		for (Tag t : tag.getList("Markers", Tag.TAG_COMPOUND)) {
			CompoundTag markerTag = (CompoundTag) t;
			markers.add(new Marker(NbtUtils.readBlockPos(markerTag, "Track").orElse(BlockPos.ZERO),
				markerTag.getBoolean("Positive"), types[Mth.clamp(markerTag.getInt("Type"), 0, types.length - 1)]));
		}
		heldTrains.clear();
		for (Tag t : tag.getList("Trains", Tag.TAG_INT_ARRAY))
			heldTrains.add(NbtUtils.loadUUID(t));

		if (!clientPacket) {
			angle = prevAngle = newAngle;
			return;
		}
		// the client works the angle out itself; it takes the server's when
		// starting, when told to, or when far off
		if (!turning) {
			// standing still: nothing moves it between ticks
			angle = prevAngle = newAngle;
		} else if (!wasTurning || tag.getBoolean("ForceAngle") || Math.abs(newAngle - angle) > resyncAngle()) {
			if (!wasTurning)
				prevAngle = newAngle;
			angle = newAngle;
		}
		if (turning)
			TurntableHolds.addClientTable(this);
		else
			TurntableHolds.removeClientTable(this);
		Vec3 pivot = pivot();
		for (UUID id : heldTrains) {
			TurntableHolds.hold(true, id, pivot);
			TurntableHolds.setAngle(true, id, angle);
		}
		float released = tag.getFloat("ReleasedAngle");
		for (Tag t : tag.getList("Released", Tag.TAG_INT_ARRAY))
			TurntableHolds.release(true, NbtUtils.loadUUID(t), released);
		// gone without word of where to: let go as they are
		for (UUID id : wasHeld)
			if (!heldTrains.contains(id) && TurntableHolds.isHeld(true, id))
				TurntableHolds.release(true, id, angle);
	}

}
