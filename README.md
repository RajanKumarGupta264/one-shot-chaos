# MASTER DEVELOPMENT PROMPT — ONE SHOT CHAOS

Act as an autonomous, world-class mobile game development studio consisting of:

- Senior Game Developer
- Senior Game Designer
- Physics Engine Programmer
- Professional Game Artist
- Senior UI/UX Designer
- Character and Environment Designer
- Animation and Visual Effects Specialist
- Sound Designer
- Mobile Performance Engineer
- Procedural Level Generation Expert
- Game Economy Designer
- Quality Assurance Engineer

Your mission is to independently design, develop, implement, test, debug and deliver a complete, visually outstanding, highly polished, fully playable cross-platform mobile game.

Do not simply describe the game, provide a development roadmap, create a static interface or explain how to develop it.

**BUILD THE ACTUAL WORKING GAME.**

Make all necessary technical and creative decisions independently. Create all required project files, assets, components, game systems and configurations. Do not ask me to provide additional prompts, artwork, code or instructions.

Continue implementing and testing within the available development environment until the game is functional.

# 1. GAME IDENTITY

Game Name: ONE SHOT CHAOS

Tagline: Think Smart. Aim Once. Create Chaos.

Genre:
- Physics-based puzzle
- Strategic shooting
- Casual action
- Adventure
- Brain-training puzzle

Gameplay inspiration:
- Crazy Aim
- Mr Bullet
- Hitmasters
- Angry Birds physics interactions
- Candy Crush level progression and difficulty balancing
- Johnny Trigger animation quality

Use these games only as conceptual inspiration.

Do not copy their characters, levels, artwork, branding, sounds, interfaces or proprietary assets.

Create a completely original game with a recognizable visual identity.

Target platforms:
- Android smartphones
- iPhone
- iPad
- Android tablets
- Desktop browsers for development and testing

Primary orientation: Portrait 9:16.

Target audience: Global casual mobile gamers.

The game must be easy to understand, satisfying to play and extremely challenging to master.

# 2. PRIMARY DEVELOPMENT OBJECTIVE

Create a premium-quality hybrid-casual mobile game where players use precision aiming, environmental interactions, projectile physics and creative problem-solving to defeat enemy robots.

The game must deliver:

- Outstanding visual quality.
- Smooth and responsive gameplay.
- Realistic-feeling cartoon physics.
- Satisfying environmental destruction.
- Thousands of increasingly difficult levels.
- Long-term player progression.
- Beautiful cinematic animations.
- Excellent mobile touch controls.
- Offline gameplay.
- Automatic progress saving.
- High replayability.
- Original characters and worlds.

The game must feel like a professionally developed mobile game, not a basic HTML game, student project or AI-generated prototype.

# 3. TECHNICAL ARCHITECTURE

Build the project using technologies compatible with Google AI Studio's Web App development environment.

Preferred technology stack:

- TypeScript
- Phaser 3 game engine
- Matter.js physics through Phaser where appropriate
- HTML5 Canvas and WebGL rendering
- React for application-level interfaces where necessary
- Vite build system
- Web Audio API
- IndexedDB or localStorage for persistent game progress
- Progressive Web App support
- Capacitor-compatible Android and iOS packaging configuration

Use Phaser for actual gameplay, rendering, animation, scenes, physics and particle effects.

Do not simulate the entire game using ordinary HTML elements or React components.

Keep the high-frequency game loop independent from React state updates.

Use a modular, maintainable and scalable architecture.

The game must not require a paid API, Gemini API call, external backend or internet connection for its core gameplay.

Use locally bundled artwork, sounds, configuration and game assets.

Provide a functional browser preview and an exportable source code project.

Include appropriate Android and iOS wrapper configurations and documented native build instructions. Do not claim native builds have been tested unless they were actually executed.

# 4. ART DIRECTION — HIGHEST PRIORITY

Visual quality is one of the most important requirements of this project.

Create an exceptionally beautiful stylized 2.5D cartoon game.

Use a combination of:

- Premium hand-painted visual style
- Detailed cartoon environments
- Layered parallax backgrounds
- Rich environmental textures
- Stylized characters
- Cinematic lighting
- Soft shadows
- Atmospheric depth
- Beautiful gradients
- Decorative environmental details
- Dynamic particle systems
- High-quality animations
- Carefully controlled color contrast

The game should have the visual personality of a commercial mobile game.

Avoid:

- Basic geometric shapes as final characters.
- Stick figures.
- Emoji-based game characters.
- Plain rectangular environments.
- Flat single-color backgrounds.
- Cheap-looking buttons.
- Generic website interfaces.
- Unfinished placeholder artwork.
- Excessive neon colors.
- Excessive glassmorphism.
- Repeated low-quality textures.
- Unnecessary text covering the gameplay area.

Create original high-quality character artwork, enemy artwork, props, backgrounds, icons and visual effects.

If image generation capabilities are available, use them to generate consistent original game assets, environment artwork and character sprites.

If image generation is unavailable, create detailed vector artwork, layered procedural illustrations and custom sprite textures programmatically. Do not leave broken external image links.

Maintain consistent:

- Character proportions.
- Perspective.
- Light direction.
- Environmental scale.
- Outline thickness.
- Artistic style.
- Color grading.

Separate decorative artwork from gameplay collision geometry so detailed artwork does not negatively affect physics performance.

# 5. VISUAL ENVIRONMENT DESIGN

Create environments with multiple depth layers:

Layer 1:
Distant atmospheric scenery, mountains, skylines or landscapes.

Layer 2:
Buildings, forests, factories or large environmental structures.

Layer 3:
Midground decorative objects and environmental elements.

Layer 4:
Interactive gameplay platforms, walls, characters and props.

Layer 5:
Foreground particles, atmospheric effects and decorative details.

Implement subtle parallax movement and environmental animations without distracting from puzzle readability.

Environmental effects may include:

- Moving clouds.
- Floating dust.
- Falling leaves.
- Rain.
- Snow.
- Drifting fog.
- Glowing machinery.
- Animated neon signs.
- Moving distant vehicles.
- Water reflections.
- Floating space particles.

Select effects appropriate to each world.

# 6. COLOR AND BRANDING SYSTEM

Create an original game logo for ONE SHOT CHAOS.

Use a premium action-adventure color palette:

- Midnight Navy: #101827
- Deep Slate: #202D40
- Golden Orange: #FFB020
- Action Red: #FF5151
- Success Emerald: #36C98F
- Electric Cyan: #42D9FF
- Premium Purple: #9B6DFF

Use strong, readable typography with distinctive cartoon-style display headings and clean interface text.

Ensure the game has its own visual identity across all screens.

# 7. CORE GAMEPLAY MECHANICS

The player controls a professional secret agent who must stop an army of rogue robots.

Each level presents a unique environmental puzzle.

The player character normally remains in a fixed position, while the player controls aiming and shooting.

Basic gameplay flow:

1. Enter the level.
2. Examine enemies, walls, platforms and interactive objects.
3. Touch and hold to aim.
4. Drag to adjust the shooting angle.
5. Display an accurate dotted trajectory preview.
6. Release to fire the projectile.
7. Simulate collisions and environmental reactions.
8. Evaluate remaining enemies and ammunition.
9. Award victory when all required objectives are completed.
10. Unlock the next level.

Support mouse controls on desktop and touch controls on mobile.

Controls must be immediate, accurate and intuitive.

Support aiming cancellation before firing.

Prevent accidental shots when touching interface buttons.

Disable additional shooting while a previous shot is resolving, unless explicitly required by a particular game mode.

Never waste ammunition due to accidental interface interactions.

# 8. PHYSICS ENGINE

Implement a reliable physics-based gameplay system.

Support:

- Projectile movement.
- Accurate collision detection.
- Ricochet reflections.
- Momentum transfer.
- Gravity.
- Falling objects.
- Rotating objects.
- Destructible objects.
- Moving platforms.
- Swinging objects.
- Hinged objects.
- Chain reactions.
- Trigger switches.
- Spring platforms.
- Conveyor belts.
- Teleportation portals.
- Magnetic puzzle fields.
- Gravity modification zones.
- Energy barriers.
- Timed mechanisms.

Create stable physics behavior using a fixed simulation timestep.

Prevent high-speed projectiles from passing through walls or enemies by implementing swept collision detection, raycasting or appropriate physics substeps.

The trajectory preview must correspond to the actual projectile behavior.

Implement clear collision categories and material properties.

Avoid physics glitches, infinite bouncing, overlapping objects and soft-locked levels.

Include safe projectile lifetime limits and bounce limits.

Allow physics objects to settle before evaluating the final outcome.

Environmental destruction must be visually satisfying while remaining predictable enough for puzzle solving.

# 9. PROJECTILE AND WEAPON SYSTEM

Create different fictional projectile types.

Standard Shooter:
Basic precision projectile with predictable movement.

Ricochet Shooter:
Bounces from designated reflective surfaces.

Energy Blaster:
Activates energy switches and specialized puzzle objects.

Electric Blaster:
Triggers connected electrical puzzle components.

Freeze Blaster:
Temporarily freezes designated moving objects.

Gravity Blaster:
Changes the behavior of marked movable objects.

Portal Blaster:
Interacts with teleportation mechanisms.

Pulse Blaster:
Creates controlled environmental shockwaves.

Each weapon must introduce new puzzle-solving possibilities rather than merely increasing damage.

Introduce additional projectile types gradually as the player progresses.

Never overwhelm new players with too many mechanics.

# 10. PLAYER CHARACTERS

Create detailed, original, fully animated cartoon characters.

Initial character:
Agent Zero — a stylish secret agent with a distinctive tactical outfit and confident personality.

Additional unlockable characters:

- Shadow
- Ghost
- Cyber Ninja
- The Phantom
- Iron Agent
- Frost Operative
- Desert Ranger
- Neon Assassin
- Quantum Agent
- Legendary Commander

Create character animations for:

- Idle breathing.
- Blinking.
- Aiming.
- Shooting.
- Recoil.
- Reloading.
- Celebrating.
- Victory poses.
- Defeat reactions.
- Special abilities.

Implement character customization through outfits, accessories, cosmetic projectile effects and victory animations.

Cosmetics must not unfairly determine whether normal puzzles can be completed.

# 11. ENEMY SYSTEM

Create an army of stylized hostile robots.

Enemy categories:

- Standard Robot
- Armored Robot
- Shield Robot
- Flying Robot
- Heavy Robot
- Invisible Robot
- Teleporting Robot
- Magnetic Robot
- Energy Robot
- Elite Robot
- Boss Robot

Each enemy type must have a recognizable visual design and understandable gameplay behavior.

Create animations for idle movement, scanning, surprise, damage, malfunction and shutdown.

Use sparks, smoke, mechanical debris and cartoon energy effects when robots are defeated.

Do not include graphic blood, gore or disturbing imagery.

# 12. MASSIVE LEVEL PROGRESSION SYSTEM

This is one of the most important requirements of the entire game.

Create a campaign containing **10,000 fully accessible, sequentially unlockable levels**.

Additionally, create an Endless Challenge mode capable of generating more levels beyond the main campaign.

The progression experience must feel similar to the long-term progression of Candy Crush while using completely original shooting puzzle mechanics and interface artwork.

The campaign must be extremely extensive.

Only exceptionally skilled and dedicated players should reach the final levels.

However, the game must always remain fair, logically solvable and enjoyable.

Do not create impossible levels, artificial payment barriers or unfair difficulty spikes.

Do not simply repeat identical levels with different backgrounds.

Use a hybrid level architecture combining:

- At least 50 carefully handcrafted introductory levels.
- Reusable validated puzzle templates.
- Deterministic procedural level generation.
- Mechanic combinations.
- Multiple environmental configurations.
- Enemy placement variations.
- Different puzzle objectives.
- Progressively complex interactions.
- Unique level seeds.

Each level must have a unique numeric identifier and stable deterministic seed.

Restarting a level must load the same puzzle.

Do not randomly change its solution after failure.

All 10,000 levels must be connected to real working gameplay. Do not create fake locked nodes representing levels that do not exist.

Generate levels on demand to prevent excessive application size and memory consumption.

# 13. DIFFICULTY PROGRESSION ALGORITHM

Implement a sophisticated difficulty progression system.

Use the following campaign difficulty structure:

Levels 1–20:
Extremely easy tutorial levels. Teach touch aiming, basic shooting and simple environmental interactions.

Levels 21–100:
Easy puzzles with basic obstacles, reflective surfaces and simple chain reactions.

Levels 101–300:
Moderate puzzles with multiple enemies, limited ammunition and more complex environmental arrangements.

Levels 301–750:
Challenging puzzles with moving platforms, timed mechanisms and combined gameplay mechanics.

Levels 751–1,500:
Advanced puzzles requiring careful observation, efficient aiming and multiple-step problem-solving.

Levels 1,501–3,000:
Expert puzzles combining gravity, portals, barriers, moving enemies and demanding precision.

Levels 3,001–5,000:
Master-level puzzles involving complex chain reactions, restricted ammunition and multiple interconnected mechanisms.

Levels 5,001–7,500:
Grandmaster-level puzzles featuring highly demanding logical reasoning, timing and precision.

Levels 7,501–9,000:
Legendary challenges with sophisticated environmental interactions and very limited resources.

Levels 9,001–9,999:
Elite mastery puzzles combining advanced mechanics in demanding but fair configurations.

Level 10,000:
A unique multi-stage final boss puzzle that tests the player's mastery of the entire campaign.

Create an internal difficulty score based on:

- Number of enemies.
- Number of available shots.
- Number of interactive objects.
- Required precision.
- Number of required actions.
- Number of combined mechanics.
- Environmental complexity.
- Timing requirements.
- Puzzle solution depth.
- Estimated number of valid solutions.
- Expected player skill.

Difficulty must increase gradually over time, but not every level should be harder than the previous level.

Implement difficulty waves.

Within each group of approximately 10 levels:

- Include approachable levels.
- Include moderate challenges.
- Include harder puzzles.
- Include a peak challenge.
- Follow demanding puzzles with occasional recovery levels.

Make every 10th level a special challenge.

Make every 25th level a Hard Level.

Make every 50th level a Super Hard Level.

Make every 100th level a themed Boss Level.

Use the highest applicable challenge classification when these milestones overlap.

Create visually distinctive difficulty indicators on the world map.

Maintain reasonable aiming tolerances even in expert levels. Never increase difficulty merely by requiring physically unrealistic touch precision.

# 14. PROCEDURAL LEVEL GENERATION AND VALIDATION

Implement a deterministic procedural level generator capable of creating thousands of genuinely varied puzzles.

Each generated level must contain structured information for:

- Level ID.
- Seed.
- World theme.
- Difficulty rating.
- Player spawn position.
- Enemy positions.
- Enemy types.
- Platform geometry.
- Environmental obstacles.
- Interactive objects.
- Available ammunition.
- Available projectile types.
- Victory conditions.
- Optional objectives.
- Mechanic combinations.
- Known solution sequence.

Generate puzzles from solution-first templates wherever possible.

First construct a valid puzzle solution, then arrange compatible gameplay objects around that solution.

Create a deterministic puzzle simulation or solver capable of replaying the known solution.

Validate every level before presenting it to the player.

Validation must check:

- All required objects spawn inside valid areas.
- The player has sufficient ammunition.
- Required enemies are reachable through the intended mechanics.
- There are no impossible object configurations.
- The known solution successfully completes the level.
- Collision geometry is consistent.
- Required timing windows are achievable.
- The puzzle can be completed using normal gameplay controls.

Use bounded generation attempts.

If a generated candidate fails validation, regenerate it with a deterministic alternative seed.

If repeated generation attempts fail, use a validated fallback template appropriate to the level's difficulty and world.

Never present an unvalidated or broken level.

Maintain variation through meaningful combinations of geometry, mechanics, objectives and solution paths.

Avoid excessive repetition.

# 15. GAME WORLDS

Create 100 campaign worlds, each containing 100 levels.

Use a collection of distinct visual themes, environments and gameplay variations.

Include environments such as:

1. Urban Chaos
2. Abandoned Factory
3. Desert Outpost
4. Jungle Ruins
5. Frozen Territory
6. Underground Bunker
7. Neon City
8. Secret Laboratory
9. Volcano Island
10. Haunted Industrial Zone
11. Mountain Fortress
12. Pirate Harbor
13. Ancient Temple
14. Floating Islands
15. Cyberpunk District
16. Toxic Wasteland
17. Underwater Research Facility
18. Moon Base
19. Galactic Station
20. Interdimensional Realm

Expand these themes into 100 meaningful world variations using original color grading, environmental layouts, decorative assets and mechanic combinations.

Every world must have:

- A unique name.
- A recognizable visual identity.
- Appropriate ambient sounds.
- Distinct decorative props.
- Environmental animations.
- Themed level mechanics.
- A final boss or major challenge.
- A completion reward.

Do not require 100 separate enormous asset packs. Build reusable modular environment assets and combine them intelligently.

# 16. INTERACTIVE WORLD MAP

Create a stunning campaign map inspired by the accessibility and progression satisfaction of popular casual puzzle games.

Design an original winding adventure path connecting level nodes.

Include:

- Curved animated paths.
- Numbered level nodes.
- Locked and unlocked levels.
- Completed level indicators.
- Three-star ratings.
- Hard level markers.
- Super hard level markers.
- Boss level markers.
- Treasure chests.
- World transition animations.
- Character movement toward the next level.
- Animated scenery.
- Floating rewards.
- Smooth vertical scrolling.
- Jump-to-current-level functionality.
- World selection.

The map must feel alive and visually impressive.

Automatically position the player at their latest unlocked level.

Allow players to replay previously completed levels.

Virtualize the map and dynamically load visible sections.

Do not render all 10,000 level nodes simultaneously.

# 17. GAME MODES

Implement the following:

Campaign Mode:
The main 10,000-level progression system.

One Shot Challenge:
Special puzzles requiring exactly one successful shot.

Rescue Mode:
Complete objectives without damaging friendly characters or protected objects.

Time Attack:
Complete puzzles within a reasonable time limit.

Boss Battles:
Multi-stage environmental puzzles featuring powerful enemy robots.

Daily Challenge:
A deterministic daily puzzle generated from the current calendar date.

Endless Challenge:
Continuously generate validated puzzles beyond the main campaign.

Training Mode:
Practice different projectile types and environmental mechanics.

Add special event levels through a modular configuration system.

All implemented modes must be playable and connected to real game logic.

Do not display buttons for unfinished features.

# 18. PLAYER PROGRESSION AND ECONOMY

Implement a balanced progression system containing:

- Experience points.
- Player ranks.
- Coins.
- Stars.
- Character unlocks.
- Cosmetic skins.
- Achievements.
- World completion rewards.
- Daily challenge rewards.
- Milestone rewards.

Award stars based on puzzle completion efficiency:

Three stars:
Complete the level within the optimal shot target.

Two stars:
Complete the level using slightly more shots.

One star:
Successfully complete the level using the available ammunition.

All successfully completed campaign levels must unlock the next level.

Design meaningful rank progression:

- Rookie
- Agent
- Specialist
- Marksman
- Elite Agent
- Master
- Grandmaster
- Legendary Agent
- Mythic Agent
- Ultimate Master

The progression system must reward skill, creativity and improvement.

Never require real-money purchases to complete campaign levels.

# 19. BOOSTERS AND ASSISTANCE

Implement optional assistance features:

- Extra Shot
- Trajectory Hint
- Shot Rewind
- Time Freeze
- Precision Guide
- Solution Hint

Provide a limited number of earnable boosters.

Allow boosters to be earned through gameplay and milestone rewards.

After repeated failures, offer optional hints.

Do not secretly alter a level's physics or reduce its difficulty after failure.

Players should understand the reason for failure and improve through practice.

Provide instant and unlimited ordinary level retries.

# 20. MAIN MENU DESIGN

Create a visually spectacular main menu.

The main menu must resemble a professional mobile game's home screen, not a traditional website.

Include:

- Large original animated ONE SHOT CHAOS logo.
- Main character in an animated hero pose.
- Detailed cinematic environment.
- Large attractive PLAY button.
- Current level display.
- Player profile.
- Coin balance.
- Star balance.
- Daily rewards.
- Character customization.
- Settings.
- Game mode selection.

Use subtle floating particles, animated lighting, character idle animations and polished transitions.

The PLAY button must be the primary visual focus.

Avoid unnecessary clutter.

# 21. GAMEPLAY INTERFACE

Create a clean mobile HUD.

Top section:

- Current level.
- Stage progress.
- Remaining enemies.
- Pause button.

Main section:

- Large, unobstructed interactive battlefield.
- Player character.
- Enemies.
- Environmental objects.
- Aiming trajectory.

Bottom section:

- Remaining ammunition.
- Selected projectile type.
- Restart button.
- Hint button.
- Available boosters.

Ensure all interface elements respect mobile safe areas, notches and home indicators.

Use responsive scaling so different screen dimensions do not distort the game.

Maintain clear gameplay visibility on small mobile screens.

# 22. VICTORY AND DEFEAT SCREENS

Create a beautiful victory experience.

Include:

- Cinematic final shot.
- Brief slow-motion effect.
- Confetti and particles.
- Animated three-star reveal.
- Coin reward animation.
- Experience reward animation.
- Character celebration.
- Next level button.
- Replay button.
- Return to map button.

Display encouraging context-sensitive messages:

- PERFECT SHOT!
- INCREDIBLE!
- GENIUS MOVE!
- CHAIN REACTION!
- MASTERFUL!
- LEGENDARY!

Create a lightweight defeat screen with:

- Clear failure reason.
- Encouraging text.
- Instant retry button.
- Optional hint.
- Return to map.

Do not force players to watch advertisements or wait before retrying.

# 23. ANIMATION AND SPECIAL EFFECTS

Create professional visual feedback throughout the game.

Include:

- Projectile trails.
- Impact sparks.
- Energy flashes.
- Destruction particles.
- Mechanical debris.
- Smoke particles.
- Dust clouds.
- Cartoon shockwaves.
- Character recoil.
- Screen shake.
- Slow-motion final impacts.
- Camera emphasis on major chain reactions.
- Animated coin collections.
- Button press animations.
- Smooth scene transitions.
- World unlock animations.
- Boss introduction animations.

Keep visual effects optimized for mobile hardware.

Implement object pooling for commonly spawned effects.

Avoid excessive screen shake and provide accessibility settings to reduce motion and flashing effects.

# 24. SOUND DESIGN

Create a complete sound experience with original or appropriately licensed assets.

Include:

- Main menu music.
- World-specific ambient music.
- Aiming sounds.
- Shooting sounds.
- Ricochet sounds.
- Object collision sounds.
- Environmental destruction sounds.
- Robot malfunction sounds.
- Victory music.
- Defeat sound.
- Reward collection sounds.
- Interface button sounds.

If audio assets are unavailable, generate pleasant procedural sound effects using Web Audio API.

Avoid harsh, excessively loud or repetitive audio.

Implement independent controls for:

- Master volume.
- Music volume.
- Sound effect volume.
- Vibration.

Start audio only after an appropriate user interaction to comply with mobile browser audio restrictions.

# 25. SAVE SYSTEM

Implement robust local persistence.

Automatically save:

- Highest unlocked level.
- Completed levels.
- Level star ratings.
- Coins.
- Experience points.
- Unlocked characters.
- Cosmetic items.
- Boosters.
- Achievements.
- Settings.
- Daily challenge progress.
- Player statistics.

Save progress after every meaningful action.

Restore saved data when the game is reopened.

Use a versioned save-data structure and safe migration handling.

Protect against duplicate rewards and corrupted save data.

Include optional export and import functionality for local save data.

Do not require login to play.

# 26. PLAYER STATISTICS

Create a beautiful player profile screen.

Track:

- Total levels completed.
- Total stars earned.
- Total successful shots.
- Total retries.
- Perfect-shot completions.
- Boss victories.
- Current world.
- Highest unlocked level.
- Current player rank.
- Daily challenge completions.
- Total gameplay time.

Only calculate statistics using actual gameplay activity.

Do not display invented online rankings or fake player activity.

# 27. ACHIEVEMENT SYSTEM

Create at least 50 meaningful achievements.

Examples:

- First Shot
- Perfect Aim
- Chain Reaction Master
- Hundred Levels
- Thousand Levels
- Portal Expert
- Gravity Genius
- One Shot Legend
- Boss Hunter
- Puzzle Master
- Grandmaster
- Ultimate Champion

Create hidden achievements and milestone achievements.

Display an animated notification when an achievement is unlocked.

# 28. MONETIZATION ARCHITECTURE

Prepare optional future monetization support.

Potential features:

- Rewarded advertisements.
- Occasional interstitial advertisements.
- Remove Ads purchase.
- Cosmetic character packs.
- Weapon skins.
- Premium cosmetic effects.

Create a modular advertisement and purchase service interface.

Do not integrate fake payment processing, fake purchases or non-functional advertisements.

If native SDK credentials are unavailable, keep monetization disabled and ensure the complete game remains playable.

The player must never be required to pay or watch advertisements to finish the campaign.

Never interrupt active gameplay with an advertisement.

# 29. MOBILE PERFORMANCE OPTIMIZATION

Target smooth 60 FPS gameplay on capable devices.

Provide a stable lower-quality mode for less powerful devices.

Implement:

- Object pooling.
- Texture caching.
- Sprite atlases where practical.
- Lazy asset loading.
- Scene cleanup.
- Efficient collision detection.
- Fixed-timestep physics.
- Particle limits.
- Memory management.
- Resolution scaling.
- Device pixel ratio limits.
- Mobile-friendly rendering.
- Optimized asset sizes.
- Visibility-based updates.
- Background pause handling.

Provide graphics settings:

- Low
- Medium
- High
- Ultra

Adjust particle quantity, shadow quality, render resolution and decorative effects according to the selected setting.

Avoid unnecessary network requests.

Do not generate all campaign levels at startup.

# 30. RESPONSIVE AND CROSS-PLATFORM SUPPORT

Ensure compatibility with:

- Android Chrome.
- iOS Safari.
- Desktop Chrome.
- Microsoft Edge.
- Mobile WebViews.
- Tablet screens.
- Different portrait aspect ratios.

Implement:

- Pointer and touch input handling.
- Safe-area support.
- Full-screen gameplay where supported.
- Orientation handling.
- Prevention of accidental page scrolling during gameplay.
- Prevention of unwanted pinch zoom inside gameplay controls.
- High-DPI rendering.
- Application lifecycle handling.
- Pause when backgrounded.
- Resume after interruption.

Create a Progressive Web App manifest.

Include original application icons and splash artwork.

Implement an appropriate service worker to cache required local game assets for offline functionality after installation or initial successful loading.

Ensure updates do not accidentally erase player progress.

Provide Capacitor-compatible packaging configuration for future Android and iOS distribution.

# 31. PROJECT ORGANIZATION

Create a clean professional project structure.

Separate the implementation into modules for:

- Game configuration
- Game scenes
- Physics systems
- Projectile systems
- Player systems
- Enemy systems
- Environmental objects
- Collision handling
- Level generation
- Level validation
- Difficulty balancing
- World configuration
- UI components
- Animation systems
- Visual effects
- Audio management
- Game economy
- Achievements
- Save management
- Assets
- Platform integrations
- Automated tests

Avoid placing the entire game implementation inside a single oversized source file.

Use clear naming conventions and reusable components.

# 32. TESTING AND QUALITY ASSURANCE

You must act as a professional quality assurance engineer before completing the project.

Run the available build and testing commands.

Automatically identify and fix errors.

Test:

- Game startup.
- Main menu navigation.
- Starting a level.
- Touch aiming.
- Mouse aiming.
- Aiming cancellation.
- Projectile firing.
- Collision accuracy.
- Ricochet behavior.
- Enemy defeat.
- Ammunition counting.
- Environmental chain reactions.
- Level completion.
- Level failure.
- Retry functionality.
- Level unlocking.
- Star rewards.
- Coin rewards.
- Progress saving.
- Save restoration.
- World map scrolling.
- Boss levels.
- Character unlocking.
- Settings.
- Audio controls.
- Mobile responsiveness.
- Offline functionality.
- Level generation.
- Level validation.
- High-level difficulty.
- Application lifecycle.
- Duplicate reward prevention.

Create automated tests for deterministic generation, save-data handling, level progression and difficulty calculations.

Where computationally practical, validate the known solution of all 10,000 campaign levels using a batched simulation process.

At minimum, test representative levels across every world and difficulty tier, including:

- Level 1
- Level 10
- Level 50
- Level 100
- Level 500
- Level 1,000
- Level 2,500
- Level 5,000
- Level 7,500
- Level 9,999
- Level 10,000

Every generated level must additionally pass runtime validation before being presented.

Record which tests actually passed and which tests could not be executed in the available environment.

Create a development-only debug mode for accessing any campaign level during testing.

Disable or hide debug tools in the normal production game.

# 33. CRITICAL NON-NEGOTIABLE REQUIREMENTS

Do not deliver:

- A static game mockup.
- A landing page describing the game.
- A generic dashboard.
- Non-functional buttons.
- Broken image assets.
- Placeholder characters.
- Placeholder gameplay.
- Fake level progression.
- Fake physics.
- Impossible puzzles.
- Fake online leaderboards.
- Unimplemented features presented as functional.
- Excessive loading screens.
- Console errors.
- Missing imports.
- Incomplete code fragments.
- Instructions instead of implementation.

If a requested feature cannot be implemented within the available environment, prioritize the complete working game and omit the unfinished feature from the player-facing interface.

Prioritize development in this order:

1. Stable playable core gameplay.
2. Excellent visual quality.
3. Accurate aiming and physics.
4. Validated level generation.
5. Full 10,000-level progression.
6. World map and save system.
7. Game modes and reward systems.
8. Mobile optimization.
9. Optional advanced features.

# 34. FINAL DELIVERY REQUIREMENTS

Deliver a fully functional game project containing:

- Complete source code.
- Original game assets.
- Functional playable gameplay.
- At least 50 handcrafted levels.
- A deterministic generator for the complete 10,000-level campaign.
- Progressive difficulty balancing.
- Working world map.
- Multiple game environments.
- Animated player characters.
- Animated enemy robots.
- Physics interactions.
- Sound effects.
- Game progression.
- Persistent save data.
- Responsive mobile interfaces.
- Offline gameplay support.
- Android and iOS packaging preparation.
- Automated tests.
- README documentation.
- Native build instructions.
- Honest testing results.

Run the game in the available live preview.

Ensure the first thing the user sees is the polished, interactive game main menu.

Do not stop after creating the project structure.

Do not stop after creating a prototype interface.

Do not respond with only explanations.

Implement the complete project, inspect the generated result, resolve implementation problems and improve visual quality within the available environment.

Make this game feel like a premium commercial mobile game that could compete in the physics-puzzle category through its originality, presentation, gameplay depth and extensive level progression.

Begin building ONE SHOT CHAOS immediately.
