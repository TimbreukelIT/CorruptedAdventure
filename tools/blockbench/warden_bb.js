// Blockbench helper for the seal warden animations (docs/plans/fase-4/MOTION-blockbench.md).
//
// Load it into a running desktop Blockbench with the MCP tool risky_eval, then call one function:
//   (() => { const repo = 'P:/Projecten/Java/wt/f4-m1';
//            eval(require('fs').readFileSync(repo + '/tools/blockbench/warden_bb.js', 'utf8'));
//            return WardenBB.open(repo, 'the_veil_warden'); })()
// A direct eval, not (0, eval): `require` only exists in the scope risky_eval runs the code in, not globally.
// `repo` is the checkout (main or a worktree) the files are read from and written to; every path is derived from it,
// so the .bbmodel never carries an absolute path into another checkout.
(function () {
    const fs = require('fs');
    const PathModule = require('path');
    const ASSETS = 'src/main/resources/assets/corruptedadventure/';
    /** Keyframe snapping of every clip: Minecraft ticks, so a key never lands between two server ticks. */
    const TICKS_PER_SECOND = 20;
    /** Project format of the GeckoLib Blockbench plugin (id `geckolib`, "GeckoLib Models & Animations"). */
    const GECKOLIB_FORMAT = 'geckolib_model';
    const MOD_ID = 'corruptedadventure';

    function slashes(path) {
        return String(path).replace(/\\/g, '/').replace(/\/+$/, '');
    }

    function paths(repo, name) {
        const root = slashes(repo);
        if (!/^[a-z0-9_]+$/.test(name)) {
            throw new Error('model name must be snake_case: ' + name);
        }
        return {
            repo: root,
            geo: `${root}/${ASSETS}geo/entity/${name}.geo.json`,
            texture: `${root}/${ASSETS}textures/entity/${name}.png`,
            animation: `${root}/${ASSETS}animations/entity/${name}.animation.json`,
            bbmodel: `${root}/art/blockbench/${name}.bbmodel`,
        };
    }

    function requireFile(path) {
        if (!fs.existsSync(path)) {
            throw new Error('missing ' + path);
        }
        return path;
    }

    /** The open project must be this model: guards against exporting one warden's clips over another's file. */
    function requireProject(name) {
        if (typeof Project === 'undefined' || !Project) {
            throw new Error('no open project; WardenBB.open first');
        }
        if (Project.name !== name) {
            throw new Error(`the active tab is "${Project.name}", not "${name}"; select it or WardenBB.open first`);
        }
        return Project;
    }

    function summary() {
        return {
            project: Project.name,
            format: Format.id,
            save_path: Project.save_path || null,
            saved: !!Project.saved,
            groups: Group.all.length,
            cubes: Cube.all.length,
            textures: Texture.all.map(t => ({name: t.name, width: t.width, height: t.height, path: t.path || null})),
            animations: Animation.all.map(a => ({name: a.name, length: a.length, loop: a.loop, snapping: a.snapping})),
            gecko_plugin: (Plugins.installed.find(plugin => plugin.id === 'geckolib') || {}).version || null,
        };
    }

    /** Points every clip at this checkout's animation file and sets the tick snapping. */
    function bindAnimations(p) {
        Animation.all.forEach(animation => {
            animation.path = p.animation;
            animation.snapping = TICKS_PER_SECOND;
        });
    }

    /**
     * Writes the open project to art/blockbench/<name>.bbmodel. The animation paths are left out of the file (they are
     * absolute and belong to one checkout; open() sets them again); texture paths are stored relative to the .bbmodel.
     */
    function save(repo, name) {
        const p = paths(repo, name);
        requireProject(name);
        fs.mkdirSync(PathModule.dirname(p.bbmodel), {recursive: true});
        Project.save_path = p.bbmodel;
        const kept = Animation.all.map(animation => animation.path);
        Animation.all.forEach(animation => { animation.path = ''; });
        let content;
        try {
            // pretty-printed whatever the user's minify setting, so diffs stay readable
            content = compileJSON(Codecs.project.compile({raw: true})) + '\n';
        } finally {
            Animation.all.forEach((animation, i) => { animation.path = kept[i]; });
        }
        fs.writeFileSync(p.bbmodel, content);
        Project.saved = true;
        return {written: p.bbmodel, bytes: content.length};
    }

    /** Two animation frames: Blockbench finishes a tab switch or a new scene on its next frames. */
    function frames() {
        return new Promise(resolve => requestAnimationFrame(() => requestAnimationFrame(resolve)));
    }

    /**
     * Waits until the project is the active tab and stays so over two frames, selecting it again when Blockbench
     * switched away (or showed the start screen, or had the project locked while loading).
     */
    function settle(project, tries = 20) {
        return frames().then(() => {
            if (Project === project) {
                return null;
            }
            if (tries <= 0) {
                throw new Error('Blockbench does not keep the tab of ' + project.name + ' active');
            }
            project.select();
            return settle(project, tries - 1);
        });
    }

    /**
     * Opens art/blockbench/<name>.bbmodel in its own tab (or selects the tab when it is already open). Returns a
     * Promise: Blockbench may switch to another tab a frame after loading, so it settles on this one first.
     */
    function open(repo, name) {
        const p = paths(repo, name);
        requireFile(p.bbmodel);
        const existing = ModelProject.all.find(project => slashes(project.save_path || '') === p.bbmodel);
        if (existing) {
            existing.select();
        } else {
            loadModelFile({name: name + '.bbmodel', path: p.bbmodel, content: fs.readFileSync(p.bbmodel, 'utf8')});
            Project.name = name;
        }
        bindAnimations(p);
        const project = Project;
        return settle(project).then(summary);
    }

    /**
     * One-time start (MOTION §5.0 Q8): a new tab from the current geo, texture and animation JSON, saved as the
     * .bbmodel. The project becomes a GeckoLib Animated Model (options.format to override); the clips are loaded after
     * the conversion, so the plugin reads their easing. Refuses to overwrite an existing .bbmodel unless
     * options.overwrite. Returns a Promise (the texture loads async).
     */
    function importModel(repo, name, options = {}) {
        const p = paths(repo, name);
        [p.geo, p.texture, p.animation].forEach(requireFile);
        if (fs.existsSync(p.bbmodel) && !options.overwrite) {
            throw new Error(p.bbmodel + ' exists: open it with WardenBB.open, or pass {overwrite: true}');
        }
        if (ModelProject.all.some(project => slashes(project.save_path || '') === p.bbmodel)) {
            throw new Error('close the open tab of ' + p.bbmodel + ' first (export its clips before, see §5)');
        }
        const format = options.format || GECKOLIB_FORMAT;
        if (!Formats[format]) {
            throw new Error(`format ${format} is unknown; install the GeckoLib plugin (id geckolib) from the store`);
        }
        loadModelFile({name: name + '.geo.json', path: p.geo, content: fs.readFileSync(p.geo, 'utf8')});
        const project = Project;
        if (Format.id !== format) {
            Formats[format].convertTo();
        }
        project.name = name;
        if (format === GECKOLIB_FORMAT) {
            project.geckolib_modid = MOD_ID;
            project.geckolib_model_type = 'Entity';
        }
        const texture = new Texture().fromPath(p.texture).add(false);
        Animator.loadFile({path: p.animation, content: fs.readFileSync(p.animation, 'utf8')});
        bindAnimations(p);
        return whenLoaded(texture).then(() => settle(project)).then(() => {
            const written = save(repo, name);
            return Object.assign(summary(), {written});
        });
    }

    function whenLoaded(texture) {
        return new Promise((resolve, reject) => {
            const started = Date.now();
            (function poll() {
                if (texture.width > 0 && texture.img && texture.img.complete) {
                    resolve(texture);
                } else if (texture.error || Date.now() - started > 10000) {
                    reject(new Error('texture did not load: ' + texture.path));
                } else {
                    setTimeout(poll, 50);
                }
            })();
        });
    }

    /**
     * The clips of the open project as GeckoLib/Bedrock animation JSON (an object). The GeckoLib plugin patches
     * buildFile and reads arguments[1][0], so it needs a (here empty = all clips) name filter.
     */
    function animationJson() {
        return Animator.buildFile(undefined, []);
    }

    /**
     * Writes all clips of the open project to the checkout's animations/entity/<name>.animation.json (or options.path),
     * then marks them saved. Run tools/textures/anim_lint.py on the file afterwards.
     */
    function exportAnimations(repo, name, options = {}) {
        const p = paths(repo, name);
        requireProject(name);
        const out = options.path ? slashes(options.path) : p.animation;
        const json = animationJson();
        fs.mkdirSync(PathModule.dirname(out), {recursive: true});
        fs.writeFileSync(out, compileJSON(json) + '\n');
        if (out === p.animation) {
            Animation.all.forEach(animation => { animation.saved = true; });   // a copy elsewhere is no save
        }
        return {written: out, clips: Object.keys(json.animations || {}).length};
    }

    /** The geometry of the open project as geo JSON, for the roundtrip check (the geo itself is not exported). */
    function exportGeo(repo, name, path) {
        requireProject(name);
        // GeckoLib geo = Bedrock geometry 1.12; the geckolib_model format's own codec is the .bbmodel one
        const json = Codecs.bedrock.compile({raw: true});
        const out = slashes(path);
        fs.mkdirSync(PathModule.dirname(out), {recursive: true});
        fs.writeFileSync(out, typeof json === 'string' ? json : compileJSON(json) + '\n');
        return {written: out};
    }

    /** Geo and animations of the open project into one directory, for tools/blockbench/roundtrip_check.py. */
    function exportRoundtrip(repo, name, dir) {
        const target = slashes(dir);
        return {
            geo: exportGeo(repo, name, `${target}/${name}.geo.json`).written,
            animation: exportAnimations(repo, name, {path: `${target}/${name}.animation.json`}).written,
        };
    }

    /**
     * Renders the open project in a private offscreen preview (the user's camera does not move) and writes a PNG.
     * options: width, height, yaw/pitch in degrees (0 = looking at the model's face), margin (1.2), clip + time
     * (seconds) for a pose. Returns a Promise.
     */
    function screenshot(path, options = {}) {
        if (!Project) { throw new Error('no project open'); }
        // Blockbench builds a new scene on its next frames: render after them, on the tab that was active at the call,
        // or the shot holds just the grid.
        return settle(Project).then(() => renderShot(path, options));
    }

    function renderShot(path, options) {
        const width = options.width || 1024;
        const height = options.height || 1024;
        if (options.clip) {
            const clip = Animation.all.find(a => a.name === options.clip || a.name.endsWith('.' + options.clip));
            if (!clip) {
                throw new Error('no clip ' + options.clip);
            }
            Modes.options.animate.select();
            clip.select();
            Timeline.setTime(options.time || 0);
            Animator.preview();
        }
        const preview = new Preview({id: 'warden_bb_shot_' + Date.now(), offscreen: true});
        try {
            preview.resize(width, height);
            const box = new THREE.Box3().setFromObject(Project.model_3d);
            const center = box.getCenter(new THREE.Vector3());
            const size = box.getSize(new THREE.Vector3());
            const yaw = THREE.MathUtils.degToRad(options.yaw === undefined ? 30 : options.yaw);
            const pitch = THREE.MathUtils.degToRad(options.pitch === undefined ? 12 : options.pitch);
            const radius = Math.max(size.x, size.y, size.z) * 0.5;
            const fov = THREE.MathUtils.degToRad(preview.camera.fov || 45);
            const distance = radius / Math.sin(fov / 2) * (options.margin || 1.2);
            const direction = new THREE.Vector3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch),
                -Math.cos(yaw) * Math.cos(pitch));
            preview.camera.position.copy(center.clone().add(direction.multiplyScalar(distance)));
            preview.controls.target.copy(center);
            preview.camera.lookAt(center);
            preview.render();
            const data = preview.canvas.toDataURL('image/png').split(',')[1];
            const out = slashes(path);
            fs.mkdirSync(PathModule.dirname(out), {recursive: true});
            fs.writeFileSync(out, Buffer.from(data, 'base64'));
            return {written: out, size: [size.x, size.y, size.z].map(v => Math.round(v * 10) / 10)};
        } finally {
            preview.delete();
        }
    }

    globalThis.WardenBB = {
        TICKS_PER_SECOND, paths, summary, open, save, importModel, exportAnimations, exportGeo, exportRoundtrip,
        screenshot,
    };
})();
