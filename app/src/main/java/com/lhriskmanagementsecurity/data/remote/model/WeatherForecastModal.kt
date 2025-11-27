data class WeatherForecastRequest(
    val site_name: String,
    val location: String,
    val date: String
)

data class WeatherForecastResponse(
    val success: Boolean,
    val site_name: String,
    val location: String,
    val date: String,
    val formatted_date: String?,
    val forecast: String?,
    val generated_at: String?,
    val error: String?,
    val message: String?
)
