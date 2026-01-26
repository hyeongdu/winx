# Remove bin/ directory from Git tracking

The `bin/` directory contains build artifacts and should not be tracked in Git. 
The files in `bin/main/` are copies of files from `src/main/resources/` that are created during the build process.

## Steps to remove bin/ from Git tracking:

1. Remove all files in `bin/` from Git tracking (but keep them locally):
   ```bash
   git rm -r --cached bin/
   ```

2. Verify `.gitignore` contains `bin/`:
   - Check that `.gitignore` has `bin/` listed (it should be on line 65)

3. Commit the changes:
   ```bash
   git add .gitignore
   git commit -m "Remove bin/ directory from Git tracking"
   ```

## Note:
- The `bin/` directory will still exist locally (it's created during build)
- Files in `bin/main/` are build artifacts copied from `src/main/resources/`
- The source files should only be in `src/main/resources/`

