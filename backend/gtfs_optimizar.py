import sqlite3
from pathlib import Path

DB = Path(__file__).parent / "gtfs.db"
con = sqlite3.connect(DB)
con.execute("DROP TABLE IF EXISTS paso")
con.execute(
    """CREATE TABLE paso AS
SELECT st.feed AS feed, st.trip_id AS trip_id, st.stop_id AS stop_id,
       CAST(st.stop_sequence AS INTEGER) AS seq,
       rep.route_id AS route_id, rep.trip_headsign AS trip_headsign
FROM (SELECT feed, MIN(trip_id) AS trip_id, route_id, trip_headsign
      FROM trips GROUP BY feed, route_id, direction_id, trip_headsign) rep
JOIN stop_times st ON st.feed = rep.feed AND st.trip_id = rep.trip_id"""
)
con.execute("CREATE INDEX ix_paso_stop ON paso(feed, stop_id)")
con.execute("CREATE INDEX ix_paso_trip ON paso(feed, trip_id)")
con.commit()
print(con.execute("SELECT feed, COUNT(*) FROM paso GROUP BY feed").fetchall())