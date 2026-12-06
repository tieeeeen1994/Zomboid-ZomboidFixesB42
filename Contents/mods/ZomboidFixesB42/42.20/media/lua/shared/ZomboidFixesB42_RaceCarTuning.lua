--[[
    Zomboid Fixes B42.20 -- shared, race car tuning (off by default)

    Vanilla's three race cars (Base.RaceCar12, RaceCar34, RaceCar58: two liveries
    each) are one template with three skins: mass 800, engineForce 7000, maxSpeed
    120, the same handling. This gives each its own numbers, fixed in TUNING below
    (until 4.2.2 they came from a sandbox text option, RaceCarTuningStats, whose
    value each server kept from its first start, so new defaults never reached
    existing servers).

    What the numbers do (42.22.2, zombie/core/physics/CarController, BaseVehicle):

    - maxSpeed (km/h): control_ForwardNew spreads the gears over it and fades the
      engine force to zero from maxSpeed to maxSpeed + 20 (Speed Demon from x 1.15).
      Raising it alone lengthens the gears and weakens acceleration, so raise
      engineForce with it. BaseVehicle copies it from the script in createPhysics,
      every time the vehicle enters the world, on each side (the driver's game runs
      the physics).
    - engineForce: engine force = engine power x (0.3 + rpm / 30000) x (1 - km/h /
      200), so no car pulls past 200 km/h whatever its numbers. Engine power is not
      read from the script while driving: Vehicles.Create.Engine sets it once when
      the car first spawns (script force x max(0.6, min(1, quality x 1.6 / 100))),
      it is saved with the car and reaches clients with the engine state.
    - mass, rollInfluence, steeringClamp, the suspension keys,
      stoppingMovementForce, offRoadEfficiency, engineLoudness, engineQuality: plain
      script fields (VehicleScript.Load), read from the script when the car's
      physics are built (engineQuality and engineLoudness only when a car first
      spawns). Not offered: steeringIncrement (no game code reads it; the steering
      speed is a constant in CarController) and wheelFriction (BaseVehicle.
      updateBulletStats replaces it every update with each tire item's own
      friction: 1.2 to 1.8 by tire, x condition, + 0.1 per installer Mechanics
      level, at most 2.3; x 0.7 off road, - 0.3 in rain).

    Handling (why a strong race car spins). Grip comes from the tires and the
    weight on them, so more engineForce for the same mass breaks the rear loose
    under throttle in a turn: stock is 7000 / 800 kg. The defaults keep each car's
    force per kg near 11.5 to 12.5 by adding mass. Steering: getSteeringClamp(speed)
    goes from 0.9 at a standstill down to steeringClamp at maxSpeed, and the turn
    rate shrinks by 1 - speed / maxSpeed, both on the car's own maxSpeed, so a
    higher maxSpeed keeps the wheels turning further at the same speed; a lower
    steeringClamp takes some of that back (not all: the 0.9 end is fixed). Traced
    (42.22.2 VehicleScript.getSteeringClamp): clamp = (0.9 - steeringClamp) x
    (1 - km/h / maxSpeed) + steeringClamp, and CarController.control moves the
    wheels towards the key at 0.06 x (1 - km/h / maxSpeed, at least 0.1) a frame.
    Grip and wheel lock are in the native Bullet vehicle (not traced).
    rollInfluence (stock 0.7) is how much cornering force rolls the body; less
    keeps the inside wheels loaded. Heavier also means a little lower top speed if
    the physics damps speed (native code, not traced).

    Limits no script reaches: BaseVehicle.updateVelocityMultiplier holds every
    wheeled car to 34 m/s = 122 km/h, and in multiplayer the driver's game cuts the
    engine at the server option SpeedLimit (10 to 150, default 70). The Java
    add-on's VehicleSpeedLimit fix replaces the 34 with the server's SpeedLimit
    (single player: no cap) on the driver's game. Without it this fix only changes
    acceleration and handling below 122 km/h, which is why it is off by default.
    The add-on also lets SpeedLimit go up to 200, where the engine formula ends, so
    maxSpeed is held to 200 here too and the fastest default car (RaceCar34) is the
    one meant to get close to it. engineForce has to grow a lot for that: the pull
    shrinks linearly to nothing at 200 km/h.

    How: at world load (OnLoadMapZones, through ScriptFixes, on the client, the
    server and in single player alike; scripts are reloaded fresh when a game is
    left) each listed script gets VehicleScript:Load(name, "vehicle X { key = v, }"),
    which sets only those keys. The physics engine keeps its own copy of each
    script (42.22.2 VehicleScript.toBullet -> Bullet.defineVehicleScript: model
    scale, mass, rollInfluence, suspensionStiffness / Compression / Damping, travel,
    rest length, wheelFriction, stoppingMovementForce, wheels, chassis shape), sent
    only from Loaded() at script load and never on a dedicated server, so it is sent
    again here (clients and single player). Until 2026-11-29 it was not: mass still
    reached the engine (BaseVehicle sets it from the script with setVehicleMass when
    a car's physics are built), but roll and springs stayed stock, so the heavier
    cars leaned until the body scraped the road in turns. Per-wheel damping and
    compression are replaced every update by the installed suspension parts'
    values, scaled by their condition (BaseVehicle.updateBulletStatsWheel), so the
    script's two only matter for a wheel without a suspension part. The option is read once: a change takes effect
    after a restart. Cars that already exist keep the engine power they spawned
    with, so on the server (and in single player) OnSpawnVehicleEnd, fired at the
    end of createPhysics, sets a tuned car's power to what vanilla's own formula
    gives for its engine quality and the new force, up or down (until 2026-11-29
    only up, so a lower force never slowed cars an earlier text had raised), and
    sends the engine state (transmitEngine). setEngineFeature stores the loudness
    x 0.37, so vanilla's spawn loudness is passed and updatePartStats recomputes it
    from the muffler. Switching the option off again leaves cars as they are.

    Brakes (42.22.2): a car brakes with the sum of its brake parts' brakeForce
    (by condition, + 2% per installer Mechanics level; BaseVehicle.updatePartStats),
    x 13 while the brake key is held (CarController.control_Braking); the script's
    brakingForce line is not read by either. Race cars take the Brake3 parts (20 /
    23 / 27 against 17 / 20 / 25), so a tuned car at 1100 kg from 200 km/h had
    about the brakes of an 800 kg car from 120.

    Why stronger brakes spun the cars (traced 2026-12-06, PZBullet64.dll 42.22.2,
    Java_zombie_core_physics_Bullet_controlVehicle -> the vehicle's control at
    0x1800126b0): per wheel, a wheel whose script says front = true gets only the
    steering, and setBrake(stoppingMovementForce while coasting + flat tire drag);
    every other wheel gets applyEngineForce(engineForce) and setBrake(brakingForce
    + the same). So every car is rear-wheel drive and brakes with its rear wheels
    only. Braking moves the weight forward, off those wheels, and Bullet's raycast
    vehicle scales a wheel's sideways grip down with its forward impulse once the
    two together pass the tire's grip (btRaycastVehicle.updateFriction, m_skidInfo),
    so a brake force past the rear tires' grip locks them and the back of the car
    swings round: 4.2.2's x 5 did, 4.2.1's x 3 nearly. No per-wheel brake reaches
    the physics from Java or Lua. So the brake parts stay as they are and the extra
    stopping is a force on the car's centre of mass against its motion
    (brakeAssist, in g): BaseVehicle.addImpulse(impulse, relPos) is public, and
    each update a client applies it with Bullet.applyCentralForceToVehicle plus a
    torque of relPos x impulse, zero for relPos 0, so it turns nothing and needs no
    grip. Bullet clears forces after every stepSimulation, and WorldSimulation steps
    in fixed 0.01 s steps (stepSimulation(0.01, 0, 0) each), so a force given once
    a frame acts for one 0.01 s step: it is scaled by frame time / 0.01. With no
    step in a frame (over 100 fps) it adds up for the next one, same total.
    addImpulse drops both when called again with a bigger one before the update
    uses it; once a frame from OnPlayerUpdate it is not.
    Grip bias: the rear wheels also carry all of the engine, so they get more grip
    than the front (gripRear): a car whose front lets go first runs wide instead of
    spinning.

    Grip (42.22.2): BaseVehicle.updateBulletStats sends every wheel's friction to
    the physics each update, = the tire part's getWheelFriction() x 0.7 off road,
    - 0.3 in rain; updatePartStats sets the part's from its tire item:
    min(2.3, getNumberByCondition(item friction, condition, 0.2) + 0.1 x installer
    Mechanics level), where getNumberByCondition(n, c, min) = round(max(min, n x
    (c + 20 x (100 - c) / 100) / 100), 2 decimals). The script's wheelFriction
    never reaches the physics. "grip" multiplies the part's value on the driver's
    game (onPlayerUpdate), worked out from the tire item every time, so it never
    compounds; the server's copy (what MP saves) stays vanilla. In single player a
    car keeps the raised value after its driver gets out, until a part changes.

    4.2.2 defaults (the user, 2026-12-05: speeds fine; at high speed they should
    steer farther without skidding; brakes too weak): grip 1.5, rollInfluence 0.4
    -> 0.2 (less weight leaves the inside wheels), brakes 3 -> 5, steeringClamp
    unchanged (0.15 / 0.12 / 0.18).
    4.2.3 (x 5 brakes spun the cars, cause above): rear brake parts at x 1 again,
    brakeAssist 0.8 g on top, grip 1.5 front / 1.8 rear.
--]]

require "ZomboidFixesB42_ScriptFixes"

local ScriptFixes = ZomboidFixesB42.ScriptFixes

-- [script full name] = script keys (VehicleScript:Load), plus keys that are not script keys (EXTRA, see
-- onPlayerUpdate): brakeAssist = extra braking in g, as a force on the car's centre; grip / gripRear = on the
-- front / rear tires' friction.
local TUNING = {
    ["Base.RaceCar12"] = { maxSpeed = 180, engineForce = 8500, mass = 1050, rollInfluence = 0.2, steeringClamp = 0.15, brakeAssist = 0.8, grip = 1.5, gripRear = 1.8 },
    ["Base.RaceCar34"] = { maxSpeed = 200, engineForce = 9000, mass = 1150, rollInfluence = 0.2, steeringClamp = 0.12, brakeAssist = 0.8, grip = 1.5, gripRear = 1.8 },
    ["Base.RaceCar58"] = { maxSpeed = 165, engineForce = 10500, mass = 1150, rollInfluence = 0.2, steeringClamp = 0.18, brakeAssist = 0.8, grip = 1.5, gripRear = 1.8 },
}
local EXTRA = { brakeAssist = true, grip = true, gripRear = true }

-- [script full name] = { EXTRA key = value }, for this world load.
local extras = {}

-- [script full name] = true for the scripts given an engineForce this world load.
local tunedForce = {}

ScriptFixes.register("RaceCarTuning", "RaceCarTuning",
    function()
        tunedForce = {}
        extras = {}
        for name, keys in pairs(TUNING) do
            local script = getScriptManager():getVehicle(name)
            if script then
                local body = {}
                for key, value in pairs(keys) do
                    if EXTRA[key] then
                        extras[script:getFullName()] = extras[script:getFullName()] or {}
                        extras[script:getFullName()][key] = value
                    else
                        body[#body + 1] = key .. " = " .. tostring(value) .. ","
                    end
                    if key == "engineForce" then tunedForce[script:getFullName()] = true end
                end
                script:Load(script:getName(), "vehicle " .. script:getName() .. " { " .. table.concat(body, " ") .. " }")
                -- the physics engine's copy (mass, roll, suspension) was taken at script load; a server has none
                if not isServer() then script:toBullet() end
                ScriptFixes.log("race car tuning: " .. name .. " " .. table.concat(body, " "))
            else
                ScriptFixes.log("race car tuning: no vehicle script " .. name)
            end
        end
    end)

--- Vanilla's spawn formula (Vehicles.Create.Engine) for a script force and an engine quality.
local function powerFor(force, quality)
    return math.floor(force * math.max(0.6, math.min(100, quality * 1.6) / 100))
end
ZomboidFixesB42.raceCarPowerFor = powerFor

-- A car keeps the engine power it spawned with: as a tuned car enters the world, set its power to what vanilla's
-- spawn formula gives for its engine quality and the tuned force, up or down (a lower force slows cars an earlier
-- version had raised).
local function onSpawnVehicleEnd(vehicle)
    if isClient() or not vehicle or not ScriptFixes.isEnabled("RaceCarTuning") then return end
    local script = vehicle:getScript()
    if not script or not tunedForce[script:getFullName()] then return end
    local quality = vehicle:getEngineQuality()
    local power = powerFor(script:getEngineForce(), quality)
    if vehicle:getEnginePower() == power then return end
    local loudness = (script:getEngineLoudness() or 100) * ((SandboxVars and SandboxVars.ZombieAttractionMultiplier) or 1)
    vehicle:setEngineFeature(quality, loudness, power)
    vehicle:updatePartStats()
    if isServer() then vehicle:transmitEngine() end
end

Events.OnSpawnVehicleEnd.Add(onSpawnVehicleEnd)

-- Brake assist: the driver's game runs the car's physics (single player too). While the car brakes, push its centre
-- of mass against its motion with brakeAssist g, so the rear-only brakes (see the header) are never asked for more
-- than the rear tires hold.
local GRAVITY = 9.81 -- m/s^2; the physics' velocity is in m/s (km/h = 3.6 x its length)
local STEP = 0.01 -- WorldSimulation's fixed physics step, s: a force given once a frame acts for one of them
local brakingSince = {} -- vehicle -> getTimestampMs() of its last braking frame
local velocity, impulse, centre -- Vector3f, made on first use

local function brakeAssist(vehicle, g)
    local now = getTimestampMs()
    local last = brakingSince[vehicle]
    if not vehicle:isBraking() then
        brakingSince[vehicle] = nil
        return
    end
    brakingSince[vehicle] = now
    if not last then return end -- the first frame has no frame time yet
    velocity = vehicle:getLinearVelocity(velocity or Vector3f.new())
    local vx, vz = velocity:x(), velocity:z()
    local speed = math.sqrt(vx * vx + vz * vz)
    if speed < 0.5 then return end
    -- eased in below 4 m/s (14 km/h) so a frame's push never reverses the car
    local force = vehicle:getMass() * g * GRAVITY * math.min(1, speed / 4) * (math.min(now - last, 100) / 1000) / STEP
    impulse = impulse or Vector3f.new()
    centre = centre or Vector3f.new()
    impulse:set(-vx / speed * force, 0, -vz / speed * force)
    vehicle:addImpulse(impulse, centre)
end

--- A tire part's friction as BaseVehicle.updatePartStats sets it (42.22.2).
local function tireFriction(item, part)
    local cond = item:getCondition()
    cond = cond + 20 * (100 - cond) / 100
    local friction = math.floor(math.max(0.2, item:getWheelFriction() * cond / 100) * 100 + 0.5) / 100
    return math.min(2.3, friction + 0.1 * part:getMechanicSkillInstaller())
end
ZomboidFixesB42.raceCarTireFriction = tireFriction

local function onPlayerUpdate(player)
    local vehicle = player:getVehicle()
    if not vehicle or not vehicle:isDriver(player) then return end
    local script = vehicle:getScript()
    local name = script and script:getFullName()
    local extra = name and extras[name]
    if not extra or not ScriptFixes.isEnabled("RaceCarTuning") then return end
    if extra.brakeAssist then brakeAssist(vehicle, extra.brakeAssist) end
    if extra.grip or extra.gripRear then
        for i = 0, vehicle:getPartCount() - 1 do
            local part = vehicle:getPartByIndex(i)
            local item = part:getInventoryItem()
            if item and item:getWheelFriction() > 0 then
                local rear = string.find(part:getId(), "Rear", 1, true)
                local friction = tireFriction(item, part) * ((rear and extra.gripRear) or extra.grip or 1)
                if math.abs(part:getWheelFriction() - friction) > 0.001 then part:setWheelFriction(friction) end
            end
        end
    end
end

if not isServer() then
    Events.OnPlayerUpdate.Add(onPlayerUpdate)
end
