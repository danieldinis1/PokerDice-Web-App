# Implementation Summary: Round Betting System

## Overview
Implemented automatic bet deduction of 1 balance unit per player at the beginning of every round, with tracking of total bets placed.

## Changes Made

### 1. Database Schema (`create-schema.sql`)
- Added `totalBets_placed` column to `dbo.USERS` table
- Default value: 0
- Type: integer NOT NULL

### 2. Domain Model (`User.kt`)
- Added `totalBetsPlaced: Int = 0` field to User data class

### 3. Repository Layer

#### RepositoryUser Interface
- Added new method: `deductBalanceAndIncrementBets(userId: Int, amount: Int)`

#### RepositoryUserJdbi Implementation
- Implemented `deductBalanceAndIncrementBets()` method
  - Deducts specified amount from user's balance
  - Increments totalBets_placed by the same amount
  - Single atomic SQL UPDATE operation

- Updated `save()` method to include totalBets_placed field
- Updated `createUser()` to initialize totalBetsPlaced to 0
- Updated `getTokenByValidationInfo()` query to include totalBets_placed column

#### UserMapper & UserAndTokenMapper
- Updated both mappers to read and map totalBets_placed from database

### 4. Service Layer

#### MatchService
- Modified `createMatch()` to deduct 1 balance and increment totalBets_placed for each player when the first round is created
- Updated Round creation to set `bet = 1` instead of `bet = 0`

#### HandsService
- Updated round completion logic in `rollDiceForPlayer()`:
  - When creating a new round, deduct 1 balance and increment totalBets_placed for all players in the match
  - Set `bet = 1` for the new round

- Updated round completion logic in `skipTurn()`:
  - When creating a new round, deduct 1 balance and increment totalBets_placed for all players in the match
  - Set `bet = 1` for the new round

### 5. HTTP Layer

#### UserOutputModel & UserHomeOutputModel
- Added `totalBetsPlaced: Int` field to both output models

#### UserController
- Updated all user response bodies to include totalBetsPlaced field:
  - `getById()` endpoint
  - `addBalance()` endpoint
  - `userHome()` endpoint

### 6. Migration Script
- Created `migration-add-totalBets.sql` for updating existing databases
- Adds totalBets_placed column with default value of 0

## Behavior

### When a Match Starts
1. First round is created
2. Each player in the match loses 1 balance
3. Each player's totalBets_placed increases by 1
4. Round bet field is set to 1

### When a Round Completes
1. If there are more rounds remaining:
   - New round is created
   - Each player loses 1 balance
   - Each player's totalBets_placed increases by 1
   - New round bet field is set to 1

### API Response Changes
All user-related endpoints now return the `totalBetsPlaced` field, allowing clients to track how much money each user has bet in total.

## Database Migration
To update an existing database, run:
```sql
ALTER TABLE dbo.USERS 
ADD COLUMN IF NOT EXISTS totalBets_placed integer NOT NULL DEFAULT 0;
```

## Notes
- The bet amount is hardcoded to 1 per round
- Betting happens automatically at round creation
- No manual betting mechanism is needed
- Users can track their total gambling activity via totalBetsPlaced field
