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

    getNeighbors:           getNeighbors,
    ownerToStyle:           ownerToStyle
  };

}(window));
