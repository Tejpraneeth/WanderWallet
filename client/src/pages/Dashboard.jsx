import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Plus, MapPin, Calendar, DollarSign, Trash2, Eye, Loader2, Plane } from 'lucide-react';
import api from '../api';

/**
 * Dashboard page displaying the user's saved trips as cards.
 * 
 * Data Flow:
 *   useEffect -> api.get('/api/trips') -> trips state -> Trip cards rendered
 *   Delete button -> api.delete('/api/trips/:id') -> re-fetch trips
 */
function Dashboard() {
  const [trips, setTrips] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const navigate = useNavigate();

  const fetchTrips = async () => {
    try {
      setLoading(true);
      const response = await api.get('/api/trips');
      setTrips(response.data);
    } catch (err) {
      setError('Failed to load trips. Please try again.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchTrips();
  }, []);

  const handleDelete = async (tripId, e) => {
    e.stopPropagation();
    if (!confirm('Are you sure you want to delete this trip?')) return;
    try {
      await api.delete(`/api/trips/${tripId}`);
      setTrips(trips.filter(t => t.id !== tripId));
    } catch (err) {
      setError('Failed to delete trip.');
    }
  };

  if (loading) {
    return (
      <div className="flex-1 flex items-center justify-center">
        <div className="text-center">
          <Loader2 className="w-10 h-10 text-indigo-500 animate-spin mx-auto mb-4" />
          <p className="text-slate-400">Loading your trips...</p>
        </div>
      </div>
    );
  }

  return (
    <div className="flex-1 bg-slate-900">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Header */}
        <div className="flex items-center justify-between mb-8">
          <div>
            <h1 className="text-3xl font-bold text-white">My Trips</h1>
            <p className="text-slate-400 mt-1">
              {trips.length === 0 ? 'No trips yet. Create your first AI-powered itinerary!' : `${trips.length} trip${trips.length > 1 ? 's' : ''} planned`}
            </p>
          </div>
          <button
            onClick={() => navigate('/create-trip')}
            className="flex items-center gap-2 px-5 py-3 rounded-xl bg-gradient-to-r from-indigo-500 to-indigo-600 text-white font-semibold hover:from-indigo-400 hover:to-indigo-500 shadow-lg shadow-indigo-500/25 hover:shadow-indigo-500/40 transition-all duration-300"
          >
            <Plus className="w-5 h-5" />
            Create New Trip
          </button>
        </div>

        {/* Error */}
        {error && (
          <div className="bg-rose-500/10 border border-rose-500/30 text-rose-400 px-4 py-3 rounded-xl mb-6 text-sm">
            {error}
          </div>
        )}

        {/* Empty State */}
        {trips.length === 0 && !error && (
          <div className="text-center py-20">
            <div className="inline-flex items-center justify-center w-20 h-20 rounded-2xl bg-slate-800 mb-6">
              <Plane className="w-10 h-10 text-slate-600" />
            </div>
            <h2 className="text-xl font-semibold text-slate-300 mb-2">No trips yet</h2>
            <p className="text-slate-500 mb-6 max-w-md mx-auto">
              Create your first AI-powered trip and let our intelligent planner craft the perfect itinerary for you.
            </p>
            <button
              onClick={() => navigate('/create-trip')}
              className="inline-flex items-center gap-2 px-6 py-3 rounded-xl bg-gradient-to-r from-emerald-500 to-emerald-600 text-white font-semibold hover:from-emerald-400 hover:to-emerald-500 shadow-lg shadow-emerald-500/25 transition-all duration-300"
            >
              <Plus className="w-5 h-5" />
              Plan Your First Trip
            </button>
          </div>
        )}

        {/* Trip Cards Grid */}
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
          {trips.map((trip) => (
            <div
              key={trip.id}
              className="group bg-slate-800/50 border border-slate-700/50 rounded-2xl overflow-hidden hover:border-indigo-500/30 hover:shadow-lg hover:shadow-indigo-500/5 transition-all duration-300 cursor-pointer"
              onClick={() => navigate(`/trip/${trip.id}`)}
            >
              {/* Card Header Gradient */}
              <div className="h-2 bg-gradient-to-r from-indigo-500 via-purple-500 to-emerald-500" />

              <div className="p-6">
                <div className="flex items-start justify-between mb-4">
                  <div className="flex items-center gap-3">
                    <div className="w-10 h-10 rounded-xl bg-indigo-500/15 flex items-center justify-center">
                      <MapPin className="w-5 h-5 text-indigo-400" />
                    </div>
                    <h3 className="text-lg font-semibold text-white group-hover:text-indigo-300 transition-colors">
                      {trip.destination}
                    </h3>
                  </div>
                  <button
                    onClick={(e) => handleDelete(trip.id, e)}
                    className="p-2 rounded-lg text-slate-500 hover:text-rose-400 hover:bg-rose-500/10 transition-all opacity-0 group-hover:opacity-100"
                    title="Delete trip"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>

                <div className="flex items-center gap-4 text-sm text-slate-400">
                  <span className="flex items-center gap-1.5">
                    <Calendar className="w-4 h-4" />
                    {trip.days} day{trip.days > 1 ? 's' : ''}
                  </span>
                  <span className="flex items-center gap-1.5">
                    <DollarSign className="w-4 h-4" />
                    ${trip.totalBudget?.toFixed(0)}
                  </span>
                </div>

                {/* Quick budget preview */}
                {trip.itineraryData?.budgetBreakdown && (
                  <div className="mt-4 flex gap-2">
                    <div className="flex-1 bg-indigo-500/10 rounded-lg px-3 py-2 text-center">
                      <p className="text-xs text-slate-500">Transport</p>
                      <p className="text-sm font-medium text-indigo-400">${trip.itineraryData.budgetBreakdown.transport?.toFixed(0)}</p>
                    </div>
                    <div className="flex-1 bg-emerald-500/10 rounded-lg px-3 py-2 text-center">
                      <p className="text-xs text-slate-500">Food</p>
                      <p className="text-sm font-medium text-emerald-400">${trip.itineraryData.budgetBreakdown.food?.toFixed(0)}</p>
                    </div>
                    <div className="flex-1 bg-amber-500/10 rounded-lg px-3 py-2 text-center">
                      <p className="text-xs text-slate-500">Activities</p>
                      <p className="text-sm font-medium text-amber-400">${trip.itineraryData.budgetBreakdown.activities?.toFixed(0)}</p>
                    </div>
                  </div>
                )}

                {/* View button */}
                <button className="mt-4 w-full flex items-center justify-center gap-2 px-4 py-2.5 rounded-xl bg-slate-700/50 text-slate-300 hover:bg-indigo-500/20 hover:text-indigo-300 transition-all text-sm font-medium">
                  <Eye className="w-4 h-4" />
                  View Itinerary
                </button>
              </div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

export default Dashboard;
