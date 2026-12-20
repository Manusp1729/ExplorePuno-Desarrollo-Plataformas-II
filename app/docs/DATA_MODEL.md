# Data model

## Remote DTOs

`CityDto` and `PlaceDto` model the fake service response. Category values arrive as strings to demonstrate boundary validation and mapping.

## Cached entities

- `CityEntity`: city overview, image, tips, and cache timestamp.
- `PlaceEntity`: city ownership, category, rating, and cache timestamp.

These rows are replaceable and can be cleared or synchronized from remote data.

## Local user entities

- `SavedPlaceEntity`: denormalized place snapshot and saved timestamp.
- `ItineraryEntity`: local trip title, city, and creation time.
- `ItineraryPlaceEntity`: denormalized place snapshot, order, visit state, and added time.

Snapshots deliberately survive ordinary city/place cache deletion.

## Operational entity

`SyncLogEntity` records operation, timestamp, result, and message. Last successful and failed sync timestamps live in DataStore because they are small application preferences, while the log is a queryable list.

## Domain models

Domain `City`, `Place`, `Itinerary`, `SyncState`, `AppSettings`, `CachePolicy`, and enums are independent from Room and Compose. Mapper functions handle transformations at data boundaries.
