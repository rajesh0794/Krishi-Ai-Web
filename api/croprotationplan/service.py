"""Illustrative crop rotations; these rules are not a field-validated model."""

ROTATION_CHAINS = {
    "Rice": ["Chickpea", "Wheat", "Mustard"],
    "Wheat": ["Soybean", "Mustard", "Maize"],
    "Cotton": ["Chickpea", "Mustard", "Wheat"],
    "Maize": ["Chickpea", "Wheat", "Mustard"],
    "Groundnut": ["Wheat", "Mustard", "Chickpea"],
    "Soybean": ["Wheat", "Mustard", "Groundnut"],
}


def build_plan(data: dict) -> dict:
    previous = data["previous_crop"].strip().title()
    if previous not in ROTATION_CHAINS:
        raise ValueError("No rotation template is available for this crop.")
    return {
        "previous_crop": previous,
        "year_plans": [{"year": index, "crop": crop} for index, crop in enumerate(ROTATION_CHAINS[previous], 1)],
        "method": "Rule-based example",
        "limitations": (
            "This example uses only the previous crop. It does not use soil readings, location, "
            "season, irrigation, disease history, market prices or field measurements. "
            "It has not been validated for your field. Confirm crop suitability and planting dates "
            "with a local agricultural expert before planting."
        ),
    }
