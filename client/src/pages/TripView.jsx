import { useState, useEffect } from 'react';
import { useParams, useNavigate } from 'react-router-dom';
import { ArrowLeft, MapPin, Calendar, DollarSign, Clock, Loader2 } from 'lucide-react';
import BudgetDonutChart from '../components/BudgetDonutChart';
import api from '../api';

/**
 * TripView: Split-screen dashboard for viewing a specific trip.
 * 
 * Left Column:  Vertical timeline mapping over the AI-generated daily events.
 * Right Column: BudgetDonutChart using Recharts to visualize budget breakdown.
 *
 * Data Flow:
 *   useParams (trip id) -> api.get('/api/trips/:id') -> trip state -> Timeline + Chart rendered
 */
function TripView() {
  const { id } = useParams();
  const navigate = useNavigate();
  const [trip, setTrip] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  useEffect(() => {
    const fetchTrip = async () => {
      try {
        const response = await api.get(`/api/trips/${id}`);
        setTrip(response.data);
      } catch (err) {
        setError('Failed to load trip details.');
      } finally {
        setLoading(false);
      }
    };
    fetchTrip();
  }, [id]);

  if (loading) {
    return (
      <div className="flex-1 flex items-center justify-center">
        <div className="text-center">
          <Loader2 className="w-10 h-10 text-indigo-500 animate-spin mx-auto mb-4" />
          <p className="text-slate-400">Loading trip details...</p>
        </div>
      </div>
    );
  }

  if (error || !trip) {
    return (
      <div className="flex-1 flex items-center justify-center">
        <div className="text-center">
          <p className="text-rose-400 mb-4">{error || 'Trip not found.'}</p>
          <button
            onClick={() => navigate('/dashboard')}
            className="text-indigo-400 hover:text-indigo-300 transition-colors"
          >
            Back to Dashboard
          </button>
        </div>
      </div>
    );
  }

  const { itineraryData } = trip;

  return (
    <div className="flex-1 bg-slate-900">
      <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
        {/* Back button */}
        <button
          onClick={() => navigate('/dashboard')}
          className="flex items-center gap-2 text-slate-400 hover:text-white transition-colors mb-6"
        >
          <ArrowLeft className="w-4 h-4" />
          Back to Dashboard
        </button>

        {/* Trip Header */}
        <div className="bg-slate-800/50 border border-slate-700/50 rounded-2xl p-6 mb-8">
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
            <div className="flex items-center gap-4">
              <div className="w-14 h-14 rounded-2xl bg-gradient-to-br from-indigo-500 to-emerald-500 flex items-center justify-center shadow-lg shadow-indigo-500/25">
                <MapPin className="w-7 h-7 text-white" />
              </div>
              <div>
                <h1 className="text-2xl sm:text-3xl font-bold text-white">{trip.destination}</h1>
                <div className="flex items-center gap-4 mt-1 text-slate-400 text-sm">
                  <span className="flex items-center gap-1.5">
                    <Calendar className="w-4 h-4" />
                    {trip.days} day{trip.days > 1 ? 's' : ''}
                  </span>
                  <span className="flex items-center gap-1.5">
                    <DollarSign className="w-4 h-4" />
                    ${trip.totalBudget?.toFixed(0)} budget
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* Split-screen Layout */}
        <div className="grid grid-cols-1 lg:grid-cols-5 gap-8">
          {/* Left Column: Timeline (takes 3/5 width) */}
          <div className="lg:col-span-3 space-y-6">
            <h2 className="text-xl font-semibold text-white">Daily Itinerary</h2>

            {itineraryData?.timeline?.map((day) => (
              <div
                key={day.day}
                className="bg-slate-800/50 border border-slate-700/50 rounded-2xl overflow-hidden"
              >
                {/* Day header */}
                <div className="bg-gradient-to-r from-indigo-500/10 to-emerald-500/10 border-b border-slate-700/50 px-6 py-4">
                  <h3 className="text-lg font-semibold text-white">
                    Day {day.day}
                  </h3>
                </div>

                {/* Events timeline */}
                <div className="p-6">
                  <div className="space-y-0">
                    {day.events?.map((event, eventIndex) => (
                      <div key={eventIndex} className="flex gap-4 group">
                        {/* Timeline line and dot */}
                        <div className="flex flex-col items-center">
                          <div className="w-3 h-3 rounded-full bg-indigo-500 ring-4 ring-indigo-500/20 flex-shrink-0 group-hover:ring-indigo-500/40 transition-all" />
                          {eventIndex < day.events.length - 1 && (
                            <div className="w-0.5 h-full bg-slate-700 min-h-[40px]" />
                          )}
                        </div>

                        {/* Event content */}
                        <div className="pb-6 flex-1 -mt-0.5">
                          <div className="flex items-start justify-between gap-3">
                            <div>
                              <span className="flex items-center gap-1.5 text-xs text-indigo-400 font-medium mb-1">
                                <Clock className="w-3 h-3" />
                                {event.time}
                              </span>
                              <p className="text-sm text-slate-200">{event.description}</p>
                            </div>
                            {event.cost != null && (
                              <span className="flex-shrink-0 text-sm font-medium text-emerald-400 bg-emerald-500/10 px-2.5 py-1 rounded-lg">
                                ${event.cost}
                              </span>
                            )}
                          </div>
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            ))}
          </div>

          {/* Right Column: Budget Chart (takes 2/5 width) */}
          <div className="lg:col-span-2 space-y-6">
            <h2 className="text-xl font-semibold text-white">Budget Analysis</h2>
            <BudgetDonutChart budgetBreakdown={itineraryData?.budgetBreakdown} />

            {/* Budget detail cards */}
            {itineraryData?.budgetBreakdown && (
              <div className="space-y-3">
                <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-4 flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="w-3 h-3 rounded-full bg-indigo-500" />
                    <span className="text-sm text-slate-300">Transport</span>
                  </div>
                  <span className="text-sm font-semibold text-white">${itineraryData.budgetBreakdown.transport?.toFixed(2)}</span>
                </div>
                <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-4 flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="w-3 h-3 rounded-full bg-emerald-500" />
                    <span className="text-sm text-slate-300">Food</span>
                  </div>
                  <span className="text-sm font-semibold text-white">${itineraryData.budgetBreakdown.food?.toFixed(2)}</span>
                </div>
                <div className="bg-slate-800/50 border border-slate-700/50 rounded-xl p-4 flex items-center justify-between">
                  <div className="flex items-center gap-3">
                    <div className="w-3 h-3 rounded-full bg-amber-500" />
                    <span className="text-sm text-slate-300">Activities</span>
                  </div>
                  <span className="text-sm font-semibold text-white">${itineraryData.budgetBreakdown.activities?.toFixed(2)}</span>
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}

export default TripView;
