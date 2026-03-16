// territory-engine.js
// Territory data model and gameplay connection for Rhythm Territory prototype.
// Vanilla JS, no dependencies. Exposes window.TerritoryEngine namespace.

(function (global) {
  'use strict';

  // ===== CONSTANTS =====

  var TERRITORY_CONSTANTS = {
    PERFECT_WEIGHT:  1.0,
    GREAT_WEIGHT:    0.75,
    GOOD_WEIGHT:     0.0,
    OK_WEIGHT:      -0.25,
    MISS_WEIGHT:    -1.0,
    SCALE_FACTOR:    0.12,
    MAX_GAIN:        8,
    MAX_LOSS:        6
  };

  // Owner id -> display hue mapping (used externally for rendering)
  var OWNER_HUES = {
    player:     280,
    ghost_easy: 150,
    ghost_med:  30,
    ghost_hard: 200
  };

  // ===== GRID INIT =====

  /**
   * initGrid(rows, cols)
   * Creates a 2D array [rows][cols] with default territory layout.
   * Each cell: { owner: string|null, defense: number, contested: boolean }
   */
  function initGrid(rows, cols) {
    var grid = [];
    var centerRow = Math.floor(rows / 2);
    var centerCol = Math.floor(cols / 2);

    for (var r = 0; r < rows; r++) {
      grid[r] = [];
      for (var c = 0; c < cols; c++) {
        grid[r][c] = { owner: null, defense: 1, contested: false };
      }
    }

    // Player owns 5-6 center hexes
    var playerCells = [
      [centerRow,     centerCol],
      [centerRow,     centerCol - 1],
      [centerRow,     centerCol + 1],
      [centerRow - 1, centerCol],
      [centerRow + 1, centerCol],
      [centerRow - 1, centerCol + 1]
    ];

    // ghost_easy (hue 150) owns 4-5 bottom hexes
    var easyRow = Math.min(rows - 1, centerRow + 2);
    var easyCells = [
      [easyRow,     centerCol],
      [easyRow,     centerCol - 1],
      [easyRow - 1, centerCol - 1],
      [easyRow,     centerCol + 1],
      [easyRow - 1, centerCol + 1]
    ];

    // ghost_med (hue 30) owns 4-5 top-right hexes
    var medRow = Math.max(0, centerRow - 2);
    var medCol = Math.min(cols - 1, centerCol + 1);
    var medCells = [
      [medRow,     medCol],
      [medRow,     Math.min(cols - 1, medCol + 1)],
      [medRow + 1, Math.min(cols - 1, medCol + 1)],
      [Math.max(0, medRow - 1), medCol],
      [medRow,     Math.max(0, medCol - 1)]
    ];

    // ghost_hard (hue 200) owns 3-4 border hexes
    var hardCells = [
      [0,          0],
      [0,          cols - 1],
      [rows - 1,   0],
      [rows - 1,   cols - 1]
    ];

    function assignCells(cells, owner) {
      cells.forEach(function (rc) {
        var row = rc[0], col = rc[1];
        if (row >= 0 && row < rows && col >= 0 && col < cols) {
          grid[row][col].owner = owner;
        }
      });
    }

    assignCells(playerCells, 'player');
    assignCells(easyCells,   'ghost_easy');
    assignCells(medCells,    'ghost_med');
    assignCells(hardCells,   'ghost_hard');

    return grid;
  }

  // ===== SERIALIZATION =====

  /**
   * gridToSaved(hexGrid)
   * Serializes the grid to a plain JSON-compatible object.
   */
  function gridToSaved(hexGrid) {
    return {
      rows: hexGrid.length,
      cols: hexGrid[0] ? hexGrid[0].length : 0,
      cells: hexGrid.map(function (row) {
        return row.map(function (cell) {
          return { owner: cell.owner, defense: cell.defense, contested: cell.contested };
        });
      })
    };
  }

  /**
   * gridFromSaved(savedData)
   * Reconstructs the grid from JSON previously produced by gridToSaved().
   */
  function gridFromSaved(savedData) {
    if (!savedData || !savedData.cells) return initGrid(7, 5);
    return savedData.cells.map(function (row) {
      return row.map(function (cell) {
        return {
          owner:     cell.owner     !== undefined ? cell.owner     : null,
          defense:   cell.defense   !== undefined ? cell.defense   : 1,
          contested: cell.contested !== undefined ? cell.contested : false
        };
      });
    });
  }

  // ===== ACCURACY-TO-TERRITORY FORMULA =====

  /**
   * calculateTerritoryDelta(tapHistory)
   * tapHistory: array of { tier } objects.
   * tier is one of: 'PERFECT', 'GREAT', 'GOOD', 'OK', 'MISS'
   * Returns an integer delta (positive = gain, negative = loss).
   */
  function calculateTerritoryDelta(tapHistory) {
    if (!tapHistory || tapHistory.length === 0) return 0;

    var C = TERRITORY_CONSTANTS;
    var weightSum = 0;

    tapHistory.forEach(function (tap) {
      switch (tap.tier) {
        case 'PERFECT': weightSum += C.PERFECT_WEIGHT;  break;
        case 'GREAT':   weightSum += C.GREAT_WEIGHT;    break;
        case 'GOOD':    weightSum += C.GOOD_WEIGHT;     break;
        case 'OK':      weightSum += C.OK_WEIGHT;       break;
        case 'MISS':    weightSum += C.MISS_WEIGHT;     break;
        default:        break;
      }
    });

    var rawDelta = weightSum * C.SCALE_FACTOR;
    var clamped = Math.max(-C.MAX_LOSS, Math.min(C.MAX_GAIN, rawDelta));
    return Math.round(clamped);
  }

  // ===== NEIGHBOR UTILITIES =====

  /**
   * getNeighbors(grid, row, col)
   * Returns array of [r, c] pairs for hex grid neighbors (offset grid, even-row shift).
   */
  function getNeighbors(grid, row, col) {
    var rows = grid.length;
    var cols = grid[0] ? grid[0].length : 0;
    var isEven = row % 2 === 0;

    // Offset hex neighbor directions
    var dirs = isEven
      ? [[-1, -1], [-1, 0], [0, -1], [0, 1], [1, -1], [1, 0]]
      : [[-1,  0], [-1, 1], [0, -1], [0, 1], [1,  0], [1,  1]];

    var result = [];
    dirs.forEach(function (d) {
      var nr = row + d[0];
      var nc = col + d[1];
      if (nr >= 0 && nr < rows && nc >= 0 && nc < cols) {
        result.push([nr, nc]);
      }
    });
    return result;
  }

  /**
   * isPlayerBorderHex(grid, row, col)
   * Returns true if this player-owned hex is adjacent to a non-player cell.
   */
  function isPlayerBorderHex(grid, row, col) {
    if (grid[row][col].owner !== 'player') return false;
    var neighbors = getNeighbors(grid, row, col);
    return neighbors.some(function (rc) {
      return grid[rc[0]][rc[1]].owner !== 'player';
    });
  }

  /**
   * getExpansionTargets(grid)
   * Returns cells adjacent to player territory, ordered by priority:
   *   1. null (unowned)
   *   2. ghost_easy
   *   3. ghost_med
   *   4. ghost_hard
   */
  function getExpansionTargets(grid) {
    var rows = grid.length;
    var cols = grid[0] ? grid[0].length : 0;
    var seen = {};
    var targets = { null: [], ghost_easy: [], ghost_med: [], ghost_hard: [] };

    for (var r = 0; r < rows; r++) {
      for (var c = 0; c < cols; c++) {
        if (grid[r][c].owner !== 'player') continue;
        var neighbors = getNeighbors(grid, r, c);
        neighbors.forEach(function (rc) {
          var nr = rc[0], nc = rc[1];
          var key = nr + '_' + nc;
          if (seen[key]) return;
          var ownerVal = grid[nr][nc].owner;
          if (ownerVal !== 'player' && targets.hasOwnProperty(ownerVal)) {
            targets[ownerVal].push([nr, nc]);
            seen[key] = true;
          } else if (ownerVal === null) {
            targets['null'].push([nr, nc]);
            seen[key] = true;
          }
        });
      }
    }

    // Priority order: unowned, ghost_easy, ghost_med, ghost_hard
    return targets['null']
      .concat(targets['ghost_easy'])
      .concat(targets['ghost_med'])
      .concat(targets['ghost_hard']);
  }

  /**
   * getShrinkTargets(grid)
   * Returns player border hexes (adjacent to non-player), sorted so outermost come first.
   */
  function getShrinkTargets(grid) {
    var rows = grid.length;
    var cols = grid[0] ? grid[0].length : 0;
    var borders = [];

    for (var r = 0; r < rows; r++) {
      for (var c = 0; c < cols; c++) {
        if (isPlayerBorderHex(grid, r, c)) {
          borders.push([r, c]);
        }
      }
    }

    return borders;
  }

  // ===== APPLY SESSION RESULT =====

  /**
   * applySessionResult(grid, accuracyPct, tapHistory)
   * Returns { newGrid, delta, gainedHexes, lostHexes }
   * newGrid is a deep copy — the original grid is NOT mutated.
   */
  function applySessionResult(grid, accuracyPct, tapHistory) {
    // Deep copy
    var newGrid = grid.map(function (row) {
      return row.map(function (cell) {
        return { owner: cell.owner, defense: cell.defense, contested: cell.contested };
      });
    });

    var delta = calculateTerritoryDelta(tapHistory);
    var gainedHexes = [];
    var lostHexes = [];

    if (delta > 0) {
      // Expand: claim adjacent hexes in priority order
      var targets = getExpansionTargets(newGrid);
      var gained = 0;
      for (var i = 0; i < targets.length && gained < delta; i++) {
        var r = targets[i][0], c = targets[i][1];
        // Mark previously contested neighbor as no longer contested
        newGrid[r][c].owner = 'player';
        newGrid[r][c].contested = false;
        gainedHexes.push([r, c]);
        gained++;
      }
    } else if (delta < 0) {
      // Shrink: lose border hexes
      var shrinkTargets = getShrinkTargets(newGrid);
      var lost = 0;
      var tolose = Math.abs(delta);
      for (var j = 0; j < shrinkTargets.length && lost < tolose; j++) {
        var sr = shrinkTargets[j][0], sc = shrinkTargets[j][1];
        newGrid[sr][sc].owner = null;
        newGrid[sr][sc].contested = false;
        lostHexes.push([sr, sc]);
        lost++;
      }
    }

    // Mark contested: player border hexes adjacent to ghost_hard get contested shimmer
    var rows = newGrid.length;
    var cols = newGrid[0] ? newGrid[0].length : 0;
    for (var pr = 0; pr < rows; pr++) {
      for (var pc = 0; pc < cols; pc++) {
        if (newGrid[pr][pc].owner !== 'player') continue;
        var nbrs = getNeighbors(newGrid, pr, pc);
        var hasHardNeighbor = nbrs.some(function (rc) {
          return newGrid[rc[0]][rc[1]].owner === 'ghost_hard';
        });
        newGrid[pr][pc].contested = hasHardNeighbor;
      }
    }

    return { newGrid: newGrid, delta: delta, gainedHexes: gainedHexes, lostHexes: lostHexes };
  }

  // ===== GHOST SYSTEM =====

  /**
   * generateGhosts(beatSeed)
   * Deterministically generates 3 ghost competitors for a given beat seed.
   * Returns an array of 3 Ghost objects:
   *   { id, hue, accuracy, tapOffsets, hexIndices }
   *
   * Ghost tiers:
   *   easy  — id='ghost_easy', hue=150, accuracy 0.55-0.65
   *   med   — id='ghost_med',  hue=30,  accuracy 0.75-0.85
   *   hard  — id='ghost_hard', hue=200, accuracy 0.88-0.95
   *
   * hexIndices are seeded flat indices into the grid rows*cols space:
   *   easy  → bottom quadrant (rows 5-6 of 7-row grid)
   *   med   → right quadrant  (cols 3-4 of 5-col grid)
   *   hard  → border region   (edges near player center)
   *
   * tapOffsets: array of per-tap timing offsets (ms) consistent with accuracy tier.
   *   Higher accuracy → tighter offsets (closer to 0ms).
   *   Uses the seeded RNG so same seed → same ghost behaviour every run.
   *
   * @param {string} beatSeed — same seed used by BeatGenerator.generateBeat()
   * @param {number} tapCount — number of tap targets in the beat (default 60)
   * @returns {Array<{id: string, hue: number, accuracy: number, tapOffsets: number[], hexIndices: number[]}>}
   */
  function generateGhosts(beatSeed, tapCount) {
    var rng = (window.BeatGenerator && BeatGenerator.seededRNG)
      ? BeatGenerator.seededRNG(beatSeed + '_ghosts')
      : (function () {
          // Minimal fallback PRNG if BeatGenerator is not loaded yet
          var seed = 0;
          for (var i = 0; i < (beatSeed + '_ghosts').length; i++) {
            seed = ((seed << 5) - seed + (beatSeed + '_ghosts').charCodeAt(i)) | 0;
          }
          seed = (seed >>> 0) ^ 0xdeadbeef;
          return function () {
            seed += 0x6d2b79f5;
            var t = seed;
            t = Math.imul(t ^ (t >>> 15), t | 1);
            t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
            return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
          };
        }());

    var nTaps = tapCount || 60;

    // Grid dimensions (match HEX_MAP_ROWS/COLS from prototype)
    var ROWS = 7, COLS = 5;
    var totalCells = ROWS * COLS;

    // Helper: pick N unique flat indices from a candidate list, seeded
    function pickIndices(candidates, count) {
      var pool = candidates.slice();
      var picked = [];
      var n = Math.min(count, pool.length);
      for (var i = 0; i < n; i++) {
        var idx = Math.floor(rng() * pool.length);
        picked.push(pool[idx]);
        pool.splice(idx, 1);
      }
      return picked;
    }

    // Build candidate flat-index pools by zone
    var bottomIndices = [];   // rows 5-6 (easy territory)
    var rightIndices  = [];   // cols 3-4 (med territory)
    var borderIndices = [];   // row 0, row ROWS-1, col 0, col COLS-1 (hard territory)

    for (var r = 0; r < ROWS; r++) {
      for (var c = 0; c < COLS; c++) {
        var flatIdx = r * COLS + c;
        if (r >= 5) bottomIndices.push(flatIdx);
        if (c >= 3) rightIndices.push(flatIdx);
        if (r === 0 || r === ROWS - 1 || c === 0 || c === COLS - 1) borderIndices.push(flatIdx);
      }
    }

    // Remove overlaps: easy first, then med avoids easy, hard avoids both
    var easyPicked = pickIndices(bottomIndices, 3);
    var easySet    = {};
    easyPicked.forEach(function (i) { easySet[i] = true; });

    var medCandidates = rightIndices.filter(function (i) { return !easySet[i]; });
    var medPicked = pickIndices(medCandidates, 3);
    var medSet = {};
    medPicked.forEach(function (i) { medSet[i] = true; });

    var hardCandidates = borderIndices.filter(function (i) { return !easySet[i] && !medSet[i]; });
    var hardPicked = pickIndices(hardCandidates, 3);

    // Accuracy values — seeded within tier ranges
    var easyAcc  = 0.55 + rng() * 0.10;  // 0.55–0.65
    var medAcc   = 0.75 + rng() * 0.10;  // 0.75–0.85
    var hardAcc  = 0.88 + rng() * 0.07;  // 0.88–0.95

    // tapOffsets: deviation window inversely proportional to accuracy
    // Perfect window = 20ms, so max offset ≈ 150 * (1 - accuracy)
    function generateOffsets(accuracy) {
      var maxOffset = Math.round(150 * (1 - accuracy)); // e.g. 0.60 → ±60ms, 0.90 → ±15ms
      var offsets = [];
      for (var i = 0; i < nTaps; i++) {
        // Normal-ish distribution: average of two uniform values
        var raw = ((rng() + rng()) / 2 - 0.5) * 2 * maxOffset;
        offsets.push(Math.round(raw));
      }
      return offsets;
    }

    return [
      {
        id:         'ghost_easy',
        hue:        150,
        accuracy:   Math.round(easyAcc * 1000) / 1000,
        tapOffsets: generateOffsets(easyAcc),
        hexIndices: easyPicked
      },
      {
        id:         'ghost_med',
        hue:        30,
        accuracy:   Math.round(medAcc * 1000) / 1000,
        tapOffsets: generateOffsets(medAcc),
        hexIndices: medPicked
      },
      {
        id:         'ghost_hard',
        hue:        200,
        accuracy:   Math.round(hardAcc * 1000) / 1000,
        tapOffsets: generateOffsets(hardAcc),
        hexIndices: hardPicked
      }
    ];
  }

  // ===== CONTESTATION =====

  /**
   * resolveContestation(hexGrid, playerAccuracy, ghosts)
   *
   * After a session, compares the player's accuracy against each ghost's accuracy
   * and flips their claimed hexes accordingly.
   *
   * Rules:
   *   - playerAccuracy is a fraction (0.0–1.0).
   *   - Per ghost: if playerAccuracy > ghost.accuracy → all ghost.hexIndices flip to 'player'.
   *   - Per ghost: if playerAccuracy <= ghost.accuracy → those hexes stay/move to that ghost.
   *   - contested = true when |playerAccuracy - ghost.accuracy| <= 0.15 (within 15%).
   *   - Hexes are identified by flat index (row * COLS + col) and mapped back to [row][col].
   *
   * @param {Array<Array<{owner,defense,contested}>>} hexGrid
   * @param {number} playerAccuracy — 0.0–1.0
   * @param {Array<{id,hue,accuracy,hexIndices}>} ghosts
   * @returns {Array<Array<{owner,defense,contested}>>} newGrid (deep copy, original not mutated)
   */
  function resolveContestation(hexGrid, playerAccuracy, ghosts) {
    if (!hexGrid || !ghosts || !ghosts.length) return hexGrid;

    var rows = hexGrid.length;
    var cols = hexGrid[0] ? hexGrid[0].length : 0;

    // Deep copy
    var newGrid = hexGrid.map(function (row) {
      return row.map(function (cell) {
        return { owner: cell.owner, defense: cell.defense, contested: cell.contested };
      });
    });

    ghosts.forEach(function (ghost) {
      var diff = playerAccuracy - ghost.accuracy;
      var isContested = Math.abs(diff) <= 0.15;
      var playerWins  = diff > 0;

      (ghost.hexIndices || []).forEach(function (flatIdx) {
        var r = Math.floor(flatIdx / cols);
        var c = flatIdx % cols;
        if (r < 0 || r >= rows || c < 0 || c >= cols) return;

        if (playerWins) {
          newGrid[r][c].owner     = 'player';
          newGrid[r][c].contested = isContested;
        } else {
          // Ghost keeps / reclaims the hex
          if (newGrid[r][c].owner !== 'player') {
            newGrid[r][c].owner = ghost.id;
          }
          newGrid[r][c].contested = isContested;
        }
      });
    });

    return newGrid;
  }

  // ===== RENDER HELPER =====

  /**
   * ownerToStyle(owner, contested)
   * Returns { fillStyle, strokeStyle, lineWidth } for canvas rendering.
   * Uses Date.now() for contested shimmer (4 Hz = 250ms cycle).
   */
  function ownerToStyle(owner, contested) {
    if (!owner) {
      return {
        fillStyle:   '#16161f',
        strokeStyle: '#1e1e2a',
        lineWidth:   0.5
      };
    }

    var hue = OWNER_HUES[owner] !== undefined ? OWNER_HUES[owner] : 280;
    var s = owner === 'player' ? 0.25 : 0.22;
    var l = owner === 'player' ? 0.55 : owner === 'ghost_hard' ? 0.45 : 0.50;

    if (contested) {
      // Shimmer: alternate between two lightness values at 4 Hz
      var phase = Math.floor(Date.now() / 250) % 2;
      l = phase === 0 ? l + 0.12 : l - 0.05;
    }

    var fillStyle = 'oklch(' + l + ' ' + s + ' ' + hue + ')';
    var strokeStyle = owner === 'player'
      ? 'oklch(' + (l + 0.20) + ' 0.28 ' + hue + ')'
      : null;

    return {
      fillStyle:   fillStyle,
      strokeStyle: strokeStyle,
      lineWidth:   owner === 'player' ? 1.5 : 0
    };
  }

  // ===== PUBLIC API =====

  global.TerritoryEngine = {
    TERRITORY_CONSTANTS:    TERRITORY_CONSTANTS,
    OWNER_HUES:             OWNER_HUES,

    initGrid:               initGrid,
    gridToSaved:            gridToSaved,
    gridFromSaved:          gridFromSaved,

    calculateTerritoryDelta: calculateTerritoryDelta,
    applySessionResult:      applySessionResult,

    generateGhosts:         generateGhosts,
    resolveContestation:    resolveContestation,

    getNeighbors:           getNeighbors,
    ownerToStyle:           ownerToStyle
  };

}(window));
